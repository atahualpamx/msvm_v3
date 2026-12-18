package com.misistemavendemas.apimovil;

import com.misistemavendemas.analisis.AnalisisInventario;
import com.misistemavendemas.analisis.AnalisisInventario.Alerta;
import com.misistemavendemas.analisis.AnalisisInventario.ResumenProducto;
import com.misistemavendemas.analisis.AnalisisInventario.Sku;
import com.misistemavendemas.entities.AlmacenProducto;
import com.misistemavendemas.entities.Tienda;
import com.misistemavendemas.entities.Usuario;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import jakarta.ejb.Stateless;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TemporalType;

/**
 * Análisis de salidas para la app (mismos cálculos que la página salida_producto): KPIs, Pareto/ABC, rotación,
 * ventas por mes, proyección, qué comprar y sin movimiento. Solo lectura y siempre acotado a UNA tienda
 * que el usuario pueda ver (si no, 404).
 */
@Stateless
public class ApiAnalisisService {

    private static final long DIA_MS = 86_400_000L;
    private static final String[] MESES = {"Ene", "Feb", "Mar", "Abr", "May", "Jun", "Jul", "Ago", "Sep", "Oct", "Nov", "Dic"};

    @PersistenceContext(unitName = "amx-corePU")
    private EntityManager em;
    @Inject
    private ApiSesionService sesion;

    public Map<String, Object> analisis(Usuario u, Integer idTienda, String desde, String hasta, int diasReposicion,
            int diasSeguridad, int diasSinMovimiento, int topN, int mesesHistoria, int mesesProyectado, String metrica,
            int pc1, int pc2, int pc3) {
        List<Tienda> permitidas = sesion.tiendasPermitidas(u);
        Tienda tienda = null;
        for (Tienda t : permitidas) {
            if (idTienda == null || t.getIdTienda().equals(idTienda)) {
                tienda = t;
                break;
            }
        }
        if (tienda == null) {
            throw new ApiException(404, "no_encontrado", "Tienda no encontrada");
        }
        diasReposicion = lim(diasReposicion, 1, 180);
        diasSeguridad = lim(diasSeguridad, 0, 90);
        diasSinMovimiento = lim(diasSinMovimiento, 7, 365);
        topN = lim(topN, 3, 20);
        mesesHistoria = lim(mesesHistoria, 3, 36);
        mesesProyectado = lim(mesesProyectado, 1, 12);
        pc1 = lim(pc1, -50, 100);
        pc2 = lim(pc2, -50, 100);
        pc3 = lim(pc3, -50, 100);
        boolean unidades = "UNIDADES".equals(metrica);

        LocalDate fin = parse(hasta, LocalDate.now());
        LocalDate ini = parse(desde, fin.minusDays(29));
        if (ini.isAfter(fin)) {
            LocalDate x = ini;
            ini = fin;
            fin = x;
        }
        if (fin.toEpochDay() - ini.toEpochDay() > 365) {
            ini = fin.minusDays(365);
        }
        Date inicio = Date.from(ini.atStartOfDay(ZoneId.systemDefault()).toInstant());
        Date finD = Date.from(fin.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant());
        Date finIncl = new Date(finD.getTime() - 1);
        int diasPeriodo = (int) (fin.toEpochDay() - ini.toEpochDay()) + 1;

        Map<String, Object> m = new LinkedHashMap<>();
        m.put("tienda", tienda.getNombre());
        m.put("desde", ini.toString());
        m.put("hasta", fin.toString());
        m.put("diasPeriodo", diasPeriodo);

        // ---- KPIs de ventas vs periodo anterior
        double[] act = totalVentas(tienda, inicio, finIncl);
        Date iniPrev = new Date(inicio.getTime() - (long) diasPeriodo * DIA_MS);
        double[] prev = totalVentas(tienda, iniPrev, new Date(inicio.getTime() - 1));
        Map<String, Object> kpi = new LinkedHashMap<>();
        kpi.put("ingreso", r2(act[0]));
        kpi.put("ventas", (long) act[1]);
        kpi.put("ticket", act[1] > 0 ? r2(act[0] / act[1]) : 0d);
        kpi.put("ingresoPrevio", r2(prev[0]));
        kpi.put("variacionIngreso", AnalisisInventario.variacionPorcentual(act[0], prev[0]));

        // ---- inventario y productos
        List<Sku> skus = cargarSkus(tienda, inicio, finIncl);
        List<ResumenProducto> productos = AnalisisInventario.agruparPorProducto(skus, diasPeriodo);
        List<Alerta> alertas = AnalisisInventario.alertasQuiebre(skus, diasPeriodo, diasReposicion, diasSeguridad);
        List<ResumenProducto> sinMov = AnalisisInventario.sinMovimiento(productos, finIncl, diasSinMovimiento);
        int agotados = 0;
        int riesgo = 0;
        for (Alerta a : alertas) {
            if ("AGOTADO".equals(a.nivel)) {
                agotados++;
            } else {
                riesgo++;
            }
        }
        int claseA = 0;
        int claseB = 0;
        int claseC = 0;
        double ingA = 0;
        double ingB = 0;
        double ingC = 0;
        double totalExist = 0;
        double totalUni = 0;
        for (ResumenProducto p : productos) {
            totalExist += p.existencia;
            totalUni += p.unidades;
            if (AnalisisInventario.CLASE_A.equals(p.clase)) {
                claseA++;
                ingA += p.ingreso;
            } else if (AnalisisInventario.CLASE_B.equals(p.clase)) {
                claseB++;
                ingB += p.ingreso;
            } else if (AnalisisInventario.CLASE_C.equals(p.clase)) {
                claseC++;
                ingC += p.ingreso;
            }
        }
        kpi.put("cobertura", AnalisisInventario.diasInventario(totalExist, totalUni, diasPeriodo));
        kpi.put("agotados", agotados);
        kpi.put("enRiesgo", riesgo);
        kpi.put("sinMovimiento", sinMov.size());
        kpi.put("productosA", claseA);
        m.put("kpi", kpi);

        // ---- Pareto / rotación (top N por ingreso; la lista ya viene ordenada)
        List<Map<String, Object>> top = new ArrayList<>();
        for (int i = 0; i < Math.min(topN, productos.size()); i++) {
            ResumenProducto p = productos.get(i);
            if (p.ingreso <= 0) {
                break;
            }
            top.add(prod(p));
        }
        m.put("top", top);
        List<ResumenProducto> porRotacion = new ArrayList<>(productos);
        porRotacion.removeIf(p -> p.unidades <= 0);
        porRotacion.sort((a, b) -> Double.compare(b.unidades, a.unidades));
        List<Map<String, Object>> rot = new ArrayList<>();
        for (int i = 0; i < Math.min(topN, porRotacion.size()); i++) {
            rot.add(prod(porRotacion.get(i)));
        }
        m.put("rotacion", rot);
        Map<String, Object> abc = new LinkedHashMap<>();
        abc.put("a", claseA);
        abc.put("b", claseB);
        abc.put("c", claseC);
        abc.put("ingresoA", r2(ingA));
        abc.put("ingresoB", r2(ingB));
        abc.put("ingresoC", r2(ingC));
        m.put("abc", abc);

        // ---- qué comprar / sin movimiento (acotados para la pantalla)
        List<Map<String, Object>> comprar = new ArrayList<>();
        for (Alerta a : alertas.subList(0, Math.min(40, alertas.size()))) {
            Map<String, Object> x = new LinkedHashMap<>();
            x.put("producto", (a.sku.marca == null ? "" : a.sku.marca + " ") + nz(a.sku.clave) + " " + nz(a.sku.color)
                    + (a.sku.talla == null || a.sku.talla.isEmpty() ? "" : " T" + a.sku.talla));
            x.put("nivel", a.nivel);
            x.put("existencia", a.sku.existencia);
            x.put("demandaDiaria", r2(a.demandaDiaria));
            x.put("diasInventario", a.diasInventario == null ? null : r1(a.diasInventario));
            x.put("sugerida", a.cantidadSugerida);
            comprar.add(x);
        }
        m.put("comprar", comprar);
        List<Map<String, Object>> parados = new ArrayList<>();
        for (ResumenProducto p : sinMov.subList(0, Math.min(40, sinMov.size()))) {
            Map<String, Object> x = prod(p);
            x.put("ultimaVenta", p.ultimaVenta == null ? null
                    : p.ultimaVenta.toInstant().atZone(ZoneId.systemDefault()).toLocalDate().toString());
            parados.add(x);
        }
        m.put("sinMovimiento", parados);

        // ---- historia mensual y proyección (la historia termina el mes anterior, igual que en la web)
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.DAY_OF_MONTH, 1);
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        Date finHist = new Date(cal.getTimeInMillis() - 1);
        cal.add(Calendar.MONTH, -mesesHistoria);
        Date desdeHist = cal.getTime();
        int mesPrimero = cal.get(Calendar.MONTH) + 1;
        int anioPrimero = cal.get(Calendar.YEAR);
        double[][] hist = historiaMensual(tienda, desdeHist, finHist, mesesHistoria);
        double[] serie = unidades ? hist[1] : hist[0];
        double[] tendencia = AnalisisInventario.pronosticar(serie, mesPrimero, mesesProyectado);
        double ultimo = serie.length == 0 ? 0d : serie[serie.length - 1];
        double[] escenario = AnalisisInventario.escenarioPorEtapas(ultimo, mesesProyectado, pc1, pc2, pc3);

        List<String> etiquetas = new ArrayList<>();
        for (int i = 0; i < mesesHistoria + mesesProyectado; i++) {
            etiquetas.add(MESES[(mesPrimero - 1 + i) % 12] + " " + (anioPrimero + (mesPrimero - 1 + i) / 12));
        }
        Map<String, Object> h = new LinkedHashMap<>();
        h.put("etiquetas", etiquetas.subList(0, mesesHistoria));
        h.put("ingresos", redondear(hist[0]));
        h.put("unidades", redondear(hist[1]));
        m.put("historia", h);
        Map<String, Object> p = new LinkedHashMap<>();
        p.put("metrica", unidades ? "UNIDADES" : "INGRESO");
        p.put("etiquetas", etiquetas);
        p.put("real", redondear(serie));
        p.put("pronostico", redondear(tendencia));
        p.put("escenario", redondear(escenario));
        p.put("usaEstacionalidad", mesesHistoria >= 24);
        m.put("proyeccion", p);
        return m;
    }

    // ------------------------------------------------------------------ consultas

    private double[] totalVentas(Tienda t, Date ini, Date fin) {
        Object[] f = (Object[]) em.createQuery("SELECT COALESCE(SUM(v.total), 0), COUNT(v) FROM Venta v "
                + "WHERE v.baja = false AND v.compraFinalizada = true AND v.idTienda = :t AND v.fechaVenta BETWEEN :i AND :f")
                .setParameter("t", t).setParameter("i", ini).setParameter("f", fin).getSingleResult();
        return new double[]{num(f[0]), num(f[1])};
    }

    private List<Sku> cargarSkus(Tienda tienda, Date inicio, Date fin) {
        List<AlmacenProducto> existencias = em.createQuery("SELECT ap FROM AlmacenProducto ap "
                + "JOIN FETCH ap.idProductoColorTipoMaterial pctm JOIN FETCH pctm.idProducto p LEFT JOIN FETCH p.idMarca "
                + "LEFT JOIN FETCH pctm.idColor LEFT JOIN FETCH ap.idTalla "
                + "WHERE ap.baja = false AND ap.idAlmacen.baja = false AND ap.idAlmacen.idTienda = :t", AlmacenProducto.class)
                .setParameter("t", tienda).getResultList();

        Map<Integer, double[]> vendido = new HashMap<>();
        @SuppressWarnings("unchecked")
        List<Object[]> vs = em.createQuery("SELECT ap.idAlmacenProducto, SUM(vp.cantidad), "
                + "SUM(vp.costoProducto * vp.cantidad - COALESCE(vp.descuentoPromocion, 0)) "
                + "FROM VentaProducto vp JOIN vp.idAlmacenProducto ap "
                + "WHERE vp.baja = false AND vp.idVenta.baja = false AND vp.idVenta.compraFinalizada = true AND vp.idVenta.idTienda = :t "
                + "AND vp.idVenta.fechaVenta BETWEEN :i AND :f GROUP BY ap.idAlmacenProducto")
                .setParameter("t", tienda).setParameter("i", inicio).setParameter("f", fin).getResultList();
        for (Object[] r : vs) {
            vendido.put(((Number) r[0]).intValue(), new double[]{num(r[1]), num(r[2])});
        }
        // SQL nativo: MAX(fechaVenta) en JPQL devuelve LocalDateTime y EclipseLink 2.7 no lo convierte
        Map<Integer, Date> ultimas = new HashMap<>();
        @SuppressWarnings("unchecked")
        List<Object[]> us = em.createNativeQuery("SELECT vp.idAlmacenProducto, MAX(v.fechaVenta) FROM VentaProducto vp "
                + "INNER JOIN Venta v ON v.idVenta = vp.idVenta WHERE vp.baja = 0 AND v.baja = 0 AND v.idTienda = ? "
                + "AND v.fechaVenta BETWEEN ? AND ? GROUP BY vp.idAlmacenProducto")
                .setParameter(1, tienda.getIdTienda())
                .setParameter(2, new Date(fin.getTime() - 400 * DIA_MS), TemporalType.TIMESTAMP)
                .setParameter(3, fin, TemporalType.TIMESTAMP).getResultList();
        for (Object[] r : us) {
            ultimas.put(((Number) r[0]).intValue(), fechaDe(r[1]));
        }

        List<Sku> skus = new ArrayList<>(existencias.size());
        for (AlmacenProducto ap : existencias) {
            Sku s = new Sku();
            s.idAlmacenProducto = ap.getIdAlmacenProducto();
            s.idPctm = ap.getIdProductoColorTipoMaterial().getIdProductoColorTipoMaterial();
            s.clave = ap.getIdProductoColorTipoMaterial().getIdProducto().getClave();
            s.marca = ap.getIdProductoColorTipoMaterial().getIdProducto().getIdMarca() == null ? ""
                    : ap.getIdProductoColorTipoMaterial().getIdProducto().getIdMarca().getNombre();
            s.color = ap.getIdProductoColorTipoMaterial().getIdColor() == null ? ""
                    : ap.getIdProductoColorTipoMaterial().getIdColor().getNombre();
            s.talla = ap.getIdTalla() == null ? "" : ap.getIdTalla().getMex();
            s.existencia = ap.getExistencia() == null ? 0d : ap.getExistencia().doubleValue();
            s.minima = ap.getCantidadMinima() == null ? null : ap.getCantidadMinima().doubleValue();
            s.maxima = ap.getCantidadMaxima() == null ? null : ap.getCantidadMaxima().doubleValue();
            double[] v = vendido.get(s.idAlmacenProducto);
            if (v != null) {
                s.unidades = v[0];
                s.ingreso = v[1];
            }
            s.ultimaVenta = ultimas.get(s.idAlmacenProducto);
            skus.add(s);
        }
        return skus;
    }

    private double[][] historiaMensual(Tienda t, Date desde, Date hasta, int meses) {
        Calendar c = Calendar.getInstance();
        c.setTime(desde);
        int anio0 = c.get(Calendar.YEAR);
        int mes0 = c.get(Calendar.MONTH);
        double[] ingreso = new double[meses];
        double[] unid = new double[meses];
        @SuppressWarnings("unchecked")
        List<Object[]> ing = em.createQuery("SELECT FUNCTION('YEAR', v.fechaVenta), FUNCTION('MONTH', v.fechaVenta), SUM(v.total) "
                + "FROM Venta v WHERE v.baja = false AND v.compraFinalizada = true AND v.idTienda = :t "
                + "AND v.fechaVenta BETWEEN :d AND :h GROUP BY FUNCTION('YEAR', v.fechaVenta), FUNCTION('MONTH', v.fechaVenta)")
                .setParameter("t", t).setParameter("d", desde).setParameter("h", hasta).getResultList();
        for (Object[] r : ing) {
            int idx = (((Number) r[0]).intValue() - anio0) * 12 + (((Number) r[1]).intValue() - 1 - mes0);
            if (idx >= 0 && idx < meses) {
                ingreso[idx] = num(r[2]);
            }
        }
        @SuppressWarnings("unchecked")
        List<Object[]> uni = em.createQuery("SELECT FUNCTION('YEAR', vp.idVenta.fechaVenta), FUNCTION('MONTH', vp.idVenta.fechaVenta), SUM(vp.cantidad) "
                + "FROM VentaProducto vp WHERE vp.baja = false AND vp.idVenta.baja = false AND vp.idVenta.compraFinalizada = true "
                + "AND vp.idVenta.idTienda = :t AND vp.idVenta.fechaVenta BETWEEN :d AND :h "
                + "GROUP BY FUNCTION('YEAR', vp.idVenta.fechaVenta), FUNCTION('MONTH', vp.idVenta.fechaVenta)")
                .setParameter("t", t).setParameter("d", desde).setParameter("h", hasta).getResultList();
        for (Object[] r : uni) {
            int idx = (((Number) r[0]).intValue() - anio0) * 12 + (((Number) r[1]).intValue() - 1 - mes0);
            if (idx >= 0 && idx < meses) {
                unid[idx] = num(r[2]);
            }
        }
        return new double[][]{ingreso, unid};
    }

    // ------------------------------------------------------------------ utilidades

    private static Map<String, Object> prod(ResumenProducto p) {
        Map<String, Object> x = new LinkedHashMap<>();
        x.put("producto", (p.marca == null || p.marca.isEmpty() ? "" : p.marca + " ") + p.getEtiqueta().trim());
        x.put("unidades", p.unidades);
        x.put("ingreso", r2(p.ingreso));
        x.put("existencia", p.existencia);
        x.put("clase", p.clase);
        x.put("acumulado", Math.round(p.porcentajeAcumulado * 1000d) / 10d);
        x.put("diasInventario", p.diasInventario == null ? null : r1(p.diasInventario));
        x.put("rotacionAnual", r1(p.rotacionAnual));
        return x;
    }

    private static List<Double> redondear(double[] a) {
        List<Double> l = new ArrayList<>(a.length);
        for (double d : a) {
            l.add(r2(d));
        }
        return l;
    }

    private static Date fechaDe(Object valor) {
        if (valor instanceof Date) {
            return new Date(((Date) valor).getTime());
        }
        if (valor instanceof java.time.LocalDateTime) {
            return Date.from(((java.time.LocalDateTime) valor).atZone(ZoneId.systemDefault()).toInstant());
        }
        return null;
    }

    private static LocalDate parse(String s, LocalDate def) {
        try {
            return s == null || s.isEmpty() ? def : LocalDate.parse(s);
        } catch (java.time.format.DateTimeParseException e) {
            return def;
        }
    }

    private static int lim(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }

    private static double num(Object o) {
        return o == null ? 0d : ((Number) o).doubleValue();
    }

    private static double r2(double v) {
        return Math.round(v * 100d) / 100d;
    }

    private static double r1(double v) {
        return Math.round(v * 10d) / 10d;
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }
}
