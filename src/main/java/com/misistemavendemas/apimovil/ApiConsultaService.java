package com.misistemavendemas.apimovil;

import com.misistemavendemas.entities.AjusteAlmacen;
import com.misistemavendemas.entities.Almacen;
import com.misistemavendemas.entities.AlmacenProducto;
import com.misistemavendemas.entities.CajaCorte;
import com.misistemavendemas.entities.Entrada;
import com.misistemavendemas.entities.Producto;
import com.misistemavendemas.entities.Tienda;
import com.misistemavendemas.entities.Transferencia;
import com.misistemavendemas.entities.Usuario;
import com.misistemavendemas.entities.Venta;
import com.misistemavendemas.entities.VentaProducto;
import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import jakarta.ejb.Stateless;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;

/**
 * Consultas de solo lectura del API móvil. TODAS se acotan a las tiendas que el usuario puede ver
 * (y por tanto a su empresa); un id de otra tienda/empresa responde 404, igual que uno inexistente.
 */
@Stateless
public class ApiConsultaService {

    private static final int TAM_MAX = 100;
    private static final int RANGO_MAX_DIAS = 92;

    @PersistenceContext(unitName = "amx-corePU")
    private EntityManager em;
    @Inject
    private ApiSesionService sesion;

    // ------------------------------------------------------------------ catálogos

    public List<Map<String, Object>> tiendas(Usuario u) {
        List<Map<String, Object>> r = new ArrayList<>();
        for (Tienda t : sesion.tiendasPermitidas(u)) {
            r.add(mapa("idTienda", t.getIdTienda(), "nombre", t.getNombre(), "numero", t.getNumeroTienda()));
        }
        return r;
    }

    public List<Map<String, Object>> almacenes(Usuario u) {
        List<Tienda> ts = sesion.tiendasPermitidas(u);
        List<Map<String, Object>> r = new ArrayList<>();
        if (ts.isEmpty()) {
            return r;
        }
        for (Almacen a : em.createQuery("SELECT a FROM Almacen a WHERE a.idTienda IN :ts AND a.baja = false "
                + "ORDER BY a.idTienda.numeroTienda, a.nombre", Almacen.class).setParameter("ts", ts).getResultList()) {
            r.add(mapa("idAlmacen", a.getIdAlmacen(), "nombre", a.getNombre(), "ubicacion", a.getUbicacion(),
                    "idTienda", a.getIdTienda().getIdTienda(), "tienda", a.getIdTienda().getNombre()));
        }
        return r;
    }

    // ------------------------------------------------------------------ ventas

    public Map<String, Object> ventas(Usuario u, Integer idTienda, String desde, String hasta, int pagina, int tam) {
        List<Tienda> ts = tiendasFiltradas(u, idTienda);
        Date[] rango = rango(desde, hasta);
        tam = tamano(tam);
        List<Map<String, Object>> items = new ArrayList<>();
        boolean hayMas = false;
        if (!ts.isEmpty()) {
            List<Venta> l = em.createQuery("SELECT v FROM Venta v WHERE v.idTienda IN :ts AND v.fechaVenta >= :d "
                    + "AND v.fechaVenta < :h AND v.compraFinalizada = true ORDER BY v.fechaVenta DESC, v.idVenta DESC", Venta.class)
                    .setParameter("ts", ts).setParameter("d", rango[0]).setParameter("h", rango[1])
                    .setFirstResult(Math.max(0, pagina) * tam).setMaxResults(tam + 1).getResultList();
            hayMas = l.size() > tam;
            for (Venta v : l.subList(0, Math.min(tam, l.size()))) {
                items.add(resumenVenta(v));
            }
        }
        return mapa("items", items, "pagina", Math.max(0, pagina), "hayMas", hayMas);
    }

    public Map<String, Object> venta(Usuario u, int idVenta) {
        Venta v = em.find(Venta.class, idVenta);
        if (v == null || !permitida(v.getIdTienda(), sesion.tiendasPermitidas(u))) {
            throw new ApiException(404, "no_encontrado", "Venta no encontrada");
        }
        Map<String, Object> m = resumenVenta(v);
        m.put("subTotal", v.getSubTotal());
        m.put("montoDescuento", v.getMontoDescuento());
        m.put("montoEfectivo", v.getMontoEfectivo());
        m.put("otroMonto", v.getOtroMonto());
        m.put("incluyeIva", v.getIncluyeIva());
        m.put("observaciones", v.getObservaciones());
        List<Map<String, Object>> lineas = new ArrayList<>();
        for (VentaProducto vp : em.createQuery("SELECT p FROM VentaProducto p WHERE p.idVenta = :v AND p.baja = false ORDER BY p.idVentaProducto",
                VentaProducto.class).setParameter("v", v).getResultList()) {
            AlmacenProducto ap = vp.getIdAlmacenProducto();
            Producto p = productoDe(ap);
            lineas.add(mapa("producto", p != null ? p.getDescripcion() : null, "clave", p != null ? p.getClave() : null,
                    "talla", vp.getIdTalla() != null ? vp.getIdTalla().getMex() : null,
                    "cantidad", vp.getCantidad(), "precio", vp.getCostoProducto(),
                    "descuento", vp.getDescuentoPromocion(), "oferta", vp.getOferta()));
        }
        m.put("lineas", lineas);
        return m;
    }

    /** Totales del periodo: ventas, canceladas, por forma de pago, por tienda y por día. */
    public Map<String, Object> resumen(Usuario u, Integer idTienda, String desde, String hasta) {
        List<Tienda> ts = tiendasFiltradas(u, idTienda);
        Date[] rango = rango(desde, hasta);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("desde", fecha(rango[0])); // inclusive
        m.put("hasta", fecha(new Date(rango[1].getTime() - 1)));
        if (ts.isEmpty()) {
            m.put("numVentas", 0L);
            m.put("total", 0d);
            m.put("ticketPromedio", 0d);
            m.put("canceladas", 0L);
            m.put("porFormaPago", new ArrayList<>());
            m.put("porTienda", new ArrayList<>());
            m.put("porDia", new ArrayList<>());
            return m;
        }
        Object[] t = em.createQuery("SELECT COUNT(v), COALESCE(SUM(v.total), 0) FROM Venta v WHERE v.idTienda IN :ts "
                + "AND v.fechaVenta >= :d AND v.fechaVenta < :h AND v.compraFinalizada = true AND v.baja = false", Object[].class)
                .setParameter("ts", ts).setParameter("d", rango[0]).setParameter("h", rango[1]).getSingleResult();
        long n = ((Number) t[0]).longValue();
        double total = ((Number) t[1]).doubleValue();
        m.put("numVentas", n);
        m.put("total", total);
        m.put("ticketPromedio", n == 0 ? 0d : Math.round(total / n * 100d) / 100d);
        m.put("canceladas", em.createQuery("SELECT COUNT(v) FROM Venta v WHERE v.idTienda IN :ts AND v.fechaVenta >= :d "
                + "AND v.fechaVenta < :h AND v.compraFinalizada = true AND v.baja = true", Long.class)
                .setParameter("ts", ts).setParameter("d", rango[0]).setParameter("h", rango[1]).getSingleResult());
//        m.put("porFormaPago", agrupar("SELECT COALESCE(v.idFormaPago.descripcion, 'Sin forma de pago'), COUNT(v), COALESCE(SUM(v.total), 0) "
//                + "FROM Venta v WHERE v.idTienda IN :ts AND v.fechaVenta >= :d AND v.fechaVenta < :h AND v.compraFinalizada = true "
//                + "AND v.baja = false GROUP BY v.idFormaPago.descripcion ORDER BY SUM(v.total) DESC", ts, rango));
        m.put("porFormaPago", calcularPorFormaPago(ts, rango));
        m.put("porTienda", agrupar("SELECT v.idTienda.nombre, COUNT(v), COALESCE(SUM(v.total), 0) FROM Venta v WHERE v.idTienda IN :ts "
                + "AND v.fechaVenta >= :d AND v.fechaVenta < :h AND v.compraFinalizada = true AND v.baja = false "
                + "GROUP BY v.idTienda.nombre ORDER BY SUM(v.total) DESC", ts, rango));
        m.put("porDia", agrupar("SELECT FUNCTION('DATE', v.fechaVenta), COUNT(v), COALESCE(SUM(v.total), 0) FROM Venta v WHERE v.idTienda IN :ts "
                + "AND v.fechaVenta >= :d AND v.fechaVenta < :h AND v.compraFinalizada = true AND v.baja = false "
                + "GROUP BY FUNCTION('DATE', v.fechaVenta) ORDER BY FUNCTION('DATE', v.fechaVenta)", ts, rango));
        return m;
    }

    /**
     * Totales por forma de pago, separando el efectivo. montoEfectivo es lo que el cliente ENTREGÓ (puede ser más que la
     * deuda, la diferencia es cambio) y otroMonto es lo cobrado con la forma de pago. Cada venta suma a cada medio que usó
     * (una venta mixta cuenta en "Efectivo" y en su otra forma), así que la suma de "num" puede superar numVentas.
     */
    private List<Map<String, Object>> calcularPorFormaPago(List<Tienda> ts, Date[] rango) {
        List<Object[]> filas = em.createQuery(
                // LEFT JOIN: con v.idFormaPago.descripcion (join interno) se perdían las ventas sin forma de pago
                "SELECT COALESCE(fp.descripcion, 'Efectivo'), v.total, v.montoEfectivo, v.otroMonto, "
                + "v.cuponDevolucion, v.montoDevolucion, v.marcarComoApartado, v.montoAbonado "
                + "FROM Venta v LEFT JOIN v.idFormaPago fp WHERE v.idTienda IN :ts AND v.fechaVenta >= :d AND v.fechaVenta < :h "
                + "AND v.compraFinalizada = true AND v.baja = false", Object[].class)
                .setParameter("ts", ts).setParameter("d", rango[0]).setParameter("h", rango[1]).getResultList();

        // [0] = número de ventas que usaron ese medio, [1] = monto acumulado
        Map<String, double[]> acum = new LinkedHashMap<>();
        for (Object[] f : filas) {
            String forma = f[0] == null ? "Efectivo" : ((String) f[0]).trim();
            double cupon = Boolean.TRUE.equals(f[4]) ? num(f[5]) : 0d;
            double abono = Boolean.TRUE.equals(f[6]) ? num(f[7]) : 0d;
            double[] r = repartoPago(num(f[1]), num(f[2]), num(f[3]), cupon + abono, esEfectivo(forma));
            sumar(acum, "Efectivo", r[0]);
            sumar(acum, esEfectivo(forma) ? "Otro" : forma, r[1]);
        }
        return acum.entrySet().stream()
                .sorted((x, y) -> Double.compare(y.getValue()[1], x.getValue()[1]))
                .map(e -> mapa("etiqueta", e.getKey(), "num", (long) e.getValue()[0],
                "total", Math.round(e.getValue()[1] * 100d) / 100d))
                .collect(java.util.stream.Collectors.toList());
    }

    private static void sumar(Map<String, double[]> acum, String medio, double monto) {
        if (monto > 0.004d) {
            double[] a = acum.computeIfAbsent(medio, k -> new double[2]);
            a[0] += 1;
            a[1] += monto;
        }
    }

    private static boolean esEfectivo(String forma) {
        return forma == null || "efectivo".equalsIgnoreCase(forma.trim());
    }

    private static double num(Object o) {
        return o instanceof Number ? ((Number) o).doubleValue() : 0d;
    }

    /**
     * Reparte una venta entre efectivo y otra forma de pago.
     * @param otrosPagos cupón de devolución + abono (ya cubiertos, no son efectivo ni la forma de pago)
     * @return {efectivo aplicado (sin el cambio), monto en la otra forma de pago, cambio entregado}
     */
    static double[] repartoPago(double total, double efectivoEntregado, double otroMonto, double otrosPagos, boolean formaEsEfectivo) {
        double otro = Math.max(0d, otroMonto);
        double deudaEfectivo = Math.max(0d, total - otro - otrosPagos);   // lo que falta cubrir con efectivo
        double efectivo = efectivoEntregado > 0d ? Math.min(efectivoEntregado, deudaEfectivo)
                : (formaEsEfectivo ? deudaEfectivo : 0d);
        double cambio = Math.max(0d, efectivoEntregado - efectivo);
        double otraForma = otro > 0d ? Math.min(otro, Math.max(0d, total))
                : (formaEsEfectivo ? 0d : Math.max(0d, total - efectivo - otrosPagos));
        return new double[]{Math.round(efectivo * 100d) / 100d, Math.round(otraForma * 100d) / 100d, Math.round(cambio * 100d) / 100d};
    }

    // ------------------------------------------------------------------ almacén

    public Map<String, Object> existencias(Usuario u, int idAlmacen, String q, boolean soloBajoMinimo, int pagina, int tam) {
        Almacen alm = almacenPermitido(u, idAlmacen);
        tam = tamano(tam);
        String filtro = q == null ? "" : q.trim().toLowerCase();
        if (filtro.length() > 60) {
            filtro = filtro.substring(0, 60);
        }
        filtro = filtro.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        StringBuilder jpql = new StringBuilder("SELECT a FROM AlmacenProducto a LEFT JOIN a.idProductoColorTipoMaterial pct "
                + "LEFT JOIN pct.idProducto p WHERE a.idAlmacen = :alm AND a.baja = false");
        if (!filtro.isEmpty()) {
            jpql.append(" AND (LOWER(p.descripcion) LIKE :q ESCAPE '\\' OR LOWER(p.clave) LIKE :q ESCAPE '\\' OR LOWER(a.codigoBarras) LIKE :q ESCAPE '\\')");
        }
        if (soloBajoMinimo) {
            jpql.append(" AND a.cantidadMinima IS NOT NULL AND a.cantidadMinima > 0 AND a.existencia <= a.cantidadMinima");
        }
        jpql.append(" ORDER BY p.descripcion, a.idAlmacenProducto");
        TypedQuery<AlmacenProducto> tq = em.createQuery(jpql.toString(), AlmacenProducto.class).setParameter("alm", alm);
        if (!filtro.isEmpty()) {
            tq.setParameter("q", "%" + filtro + "%");
        }
        List<AlmacenProducto> l = tq.setFirstResult(Math.max(0, pagina) * tam).setMaxResults(tam + 1).getResultList();
        List<Map<String, Object>> items = new ArrayList<>();
        for (AlmacenProducto a : l.subList(0, Math.min(tam, l.size()))) {
            items.add(filaExistencia(a));
        }
        return mapa("almacen", alm.getNombre(), "items", items, "pagina", Math.max(0, pagina), "hayMas", l.size() > tam);
    }

    public Map<String, Object> existenciaPorCodigo(Usuario u, int idAlmacen, String codigo) {
        Almacen alm = almacenPermitido(u, idAlmacen);
        if (codigo == null || codigo.trim().isEmpty() || codigo.length() > 60) {
            throw new ApiException(400, "datos_invalidos", "Código inválido");
        }
        List<AlmacenProducto> l = em.createQuery("SELECT a FROM AlmacenProducto a WHERE a.idAlmacen = :alm AND a.baja = false "
                + "AND a.codigoBarras = :c", AlmacenProducto.class).setParameter("alm", alm).setParameter("c", codigo.trim())
                .setMaxResults(1).getResultList();
        if (l.isEmpty()) {
            throw new ApiException(404, "no_encontrado", "No hay producto con ese código en el almacén");
        }
        return filaExistencia(l.get(0));
    }

    public Map<String, Object> ajustes(Usuario u, int idAlmacen, int pagina, int tam) {
        Almacen alm = almacenPermitido(u, idAlmacen);
        tam = tamano(tam);
        List<AjusteAlmacen> l = em.createQuery("SELECT j FROM AjusteAlmacen j WHERE j.idAlmacenProducto.idAlmacen = :alm "
                + "ORDER BY j.fechaMovimieno DESC, j.idAjusteAlmacen DESC", AjusteAlmacen.class).setParameter("alm", alm)
                .setFirstResult(Math.max(0, pagina) * tam).setMaxResults(tam + 1).getResultList();
        List<Map<String, Object>> items = new ArrayList<>();
        for (AjusteAlmacen j : l.subList(0, Math.min(tam, l.size()))) {
            Producto p = productoDe(j.getIdAlmacenProducto());
            items.add(mapa("idAjuste", j.getIdAjusteAlmacen(), "fecha", fechaHora(j.getFechaMovimieno()),
                    "producto", p != null ? p.getDescripcion() : null, "cantidadAnterior", j.getCantidadAnterior(),
                    "cantidadNueva", j.getCantidadNueva(), "motivo", j.getMotivoAjuste(),
                    "usuario", j.getIdUsuario() != null ? j.getIdUsuario().getNombreUsuario() : null));
        }
        return mapa("items", items, "pagina", Math.max(0, pagina), "hayMas", l.size() > tam);
    }

    // ------------------------------------------------------------------ movimientos

    public Map<String, Object> entradas(Usuario u, String desde, String hasta, int pagina, int tam) {
        List<Tienda> ts = sesion.tiendasPermitidas(u);
        Date[] rango = rango(desde, hasta);
        tam = tamano(tam);
        List<Map<String, Object>> items = new ArrayList<>();
        boolean hayMas = false;
        if (!ts.isEmpty()) {
            List<Entrada> l = em.createQuery("SELECT e FROM Entrada e WHERE e.idAlmacen.idTienda IN :ts AND e.baja = false "
                    + "AND e.fechaRecepcion >= :d AND e.fechaRecepcion < :h ORDER BY e.fechaRecepcion DESC, e.idEntrada DESC", Entrada.class)
                    .setParameter("ts", ts).setParameter("d", rango[0]).setParameter("h", rango[1])
                    .setFirstResult(Math.max(0, pagina) * tam).setMaxResults(tam + 1).getResultList();
            hayMas = l.size() > tam;
            for (Entrada e : l.subList(0, Math.min(tam, l.size()))) {
                items.add(mapa("idEntrada", e.getIdEntrada(), "folio", e.getAnio() + "-" + e.getConsecutivo(),
                        "fecha", fechaHora(e.getFechaRecepcion()), "almacen", e.getIdAlmacen().getNombre(),
                        "factura", e.getNumeroFactura(), "montoTotal", e.getMontoTotal(), "aCredito", e.getACredito()));
            }
        }
        return mapa("items", items, "pagina", Math.max(0, pagina), "hayMas", hayMas);
    }

    public Map<String, Object> transferencias(Usuario u, String desde, String hasta, int pagina, int tam) {
        List<Tienda> ts = sesion.tiendasPermitidas(u);
        Date[] rango = rango(desde, hasta);
        tam = tamano(tam);
        List<Map<String, Object>> items = new ArrayList<>();
        boolean hayMas = false;
        if (!ts.isEmpty()) {
            List<Transferencia> l = em.createQuery("SELECT t FROM Transferencia t WHERE (t.baja = false OR t.baja IS NULL) "
                    + "AND (t.idTiendaOrigen IN :ts OR t.idTiendaDestino IN :ts) AND t.fechaTransferencia >= :d AND t.fechaTransferencia < :h "
                    + "ORDER BY t.fechaTransferencia DESC, t.idTransferencia DESC", Transferencia.class)
                    .setParameter("ts", ts).setParameter("d", rango[0]).setParameter("h", rango[1])
                    .setFirstResult(Math.max(0, pagina) * tam).setMaxResults(tam + 1).getResultList();
            hayMas = l.size() > tam;
            for (Transferencia t : l.subList(0, Math.min(tam, l.size()))) {
                items.add(mapa("idTransferencia", t.getIdTransferencia(), "fechaEnvio", fechaHora(t.getFechaTransferencia()),
                        "fechaRecepcion", fechaHora(t.getFechaRecepcion()),
                        "origen", t.getIdTiendaOrigen() != null ? t.getIdTiendaOrigen().getNombre() : null,
                        "destino", t.getIdTiendaDestino() != null ? t.getIdTiendaDestino().getNombre() : null,
                        "recibida", t.getFechaRecepcion() != null, "observaciones", t.getObservaciones()));
            }
        }
        return mapa("items", items, "pagina", Math.max(0, pagina), "hayMas", hayMas);
    }

    public Map<String, Object> cortes(Usuario u, Integer idTienda, String desde, String hasta, int pagina, int tam) {
        List<Tienda> ts = tiendasFiltradas(u, idTienda);
        Date[] rango = rango(desde, hasta);
        tam = tamano(tam);
        List<Map<String, Object>> items = new ArrayList<>();
        boolean hayMas = false;
        if (!ts.isEmpty()) {
            List<CajaCorte> l = em.createQuery("SELECT c FROM CajaCorte c WHERE c.idCaja.idTienda IN :ts AND c.fechaInicioCorte >= :d "
                    + "AND c.fechaInicioCorte < :h ORDER BY c.fechaInicioCorte DESC, c.idCajaCorte DESC", CajaCorte.class)
                    .setParameter("ts", ts).setParameter("d", rango[0]).setParameter("h", rango[1])
                    .setFirstResult(Math.max(0, pagina) * tam).setMaxResults(tam + 1).getResultList();
            hayMas = l.size() > tam;
            for (CajaCorte c : l.subList(0, Math.min(tam, l.size()))) {
                items.add(mapa("idCajaCorte", c.getIdCajaCorte(), "folio", c.getAnio() + "-" + c.getNumeroCorte(),
                        "tienda", c.getIdCaja().getIdTienda().getNombre(), "caja", c.getIdCaja().getNumeroCaja(),
                        "inicio", fechaHora(c.getFechaInicioCorte()), "fin", fechaHora(c.getFechaTerminoCorte()),
                        "efectivoInicial", c.getEfectivoInicial(), "venta", c.getVenta(), "gasto", c.getGasto(),
                        "efectivoFinal", c.getEfectivoFinal(), "diferencia", c.getDiferenciaEfectivo(),
                        "finalizado", Boolean.TRUE.equals(c.getCorteFinalizado())));
            }
        }
        return mapa("items", items, "pagina", Math.max(0, pagina), "hayMas", hayMas);
    }

    // ------------------------------------------------------------------ helpers (visibles al servicio de inventario)

    public Almacen almacenPermitido(Usuario u, int idAlmacen) {
        Almacen a = em.find(Almacen.class, idAlmacen);
        if (a == null || a.getBaja() || !permitida(a.getIdTienda(), sesion.tiendasPermitidas(u))) {
            throw new ApiException(404, "no_encontrado", "Almacén no encontrado");
        }
        return a;
    }

    static boolean permitida(Tienda t, List<Tienda> ts) {
        if (t == null) {
            return false;
        }
        for (Tienda x : ts) {
            if (x.getIdTienda().equals(t.getIdTienda())) {
                return true;
            }
        }
        return false;
    }

    private List<Tienda> tiendasFiltradas(Usuario u, Integer idTienda) {
        List<Tienda> ts = sesion.tiendasPermitidas(u);
        if (idTienda == null) {
            return ts;
        }
        List<Tienda> r = new ArrayList<>();
        for (Tienda t : ts) {
            if (t.getIdTienda().equals(idTienda)) {
                r.add(t);
            }
        }
        if (r.isEmpty()) {
            throw new ApiException(404, "no_encontrado", "Tienda no encontrada");
        }
        return r;
    }

    private Map<String, Object> resumenVenta(Venta v) {
        String forma = v.getIdFormaPago() != null ? v.getIdFormaPago().getDescripcion() : "Efectivo";
        double cupon = Boolean.TRUE.equals(v.getCuponDevolucion()) ? num(v.getMontoDevolucion()) : 0d;
        double abono = Boolean.TRUE.equals(v.getMarcarComoApartado()) ? num(v.getMontoAbonado()) : 0d;
        double[] r = repartoPago(num(v.getTotal()), num(v.getMontoEfectivo()), num(v.getOtroMonto()), cupon + abono, esEfectivo(forma));
        // Desglose del pago: el efectivo aparece junto a la forma de pago (venta mixta: "Efectivo + Tarjeta Débito")
        List<Map<String, Object>> pagos = new ArrayList<>();
        if (r[0] > 0d) {
            pagos.add(mapa("formaPago", "Efectivo", "monto", r[0]));
        }
        if (r[1] > 0d) {
            pagos.add(mapa("formaPago", esEfectivo(forma) ? "Otro" : forma, "monto", r[1]));
        }
        StringBuilder etiqueta = new StringBuilder();
        for (Map<String, Object> p : pagos) {
            etiqueta.append(etiqueta.length() == 0 ? "" : " + ").append(p.get("formaPago"));
        }
        return mapa("idVenta", v.getIdVenta(), "folio", v.getAnio() + "-" + v.getConsecutivo(),
                "fecha", fechaHora(v.getFechaVenta()), "tienda", v.getIdTienda() != null ? v.getIdTienda().getNombre() : null,
                "total", v.getTotal(), "formaPago", etiqueta.length() > 0 ? etiqueta.toString() : forma,
                "pagos", pagos, "efectivo", r[0], "cambio", r[2],
                "usuario", v.getIdUsuario() != null ? v.getIdUsuario().getNombreUsuario() : null,
                "cancelada", v.getBaja(), "apartado", Boolean.TRUE.equals(v.getMarcarComoApartado()));
    }

    private Map<String, Object> filaExistencia(AlmacenProducto a) {
        Producto p = productoDe(a);
        BigDecimal ex = a.getExistencia() == null ? BigDecimal.ZERO : a.getExistencia();
        boolean bajo = a.getCantidadMinima() != null && a.getCantidadMinima().signum() > 0 && ex.compareTo(a.getCantidadMinima()) <= 0;
        return mapa("idAlmacenProducto", a.getIdAlmacenProducto(), "idProducto", p != null ? p.getIdProducto() : null, "clave", p != null ? p.getClave() : null,
                "producto", p != null ? p.getDescripcion() : null,
                "talla", a.getIdTalla() != null ? a.getIdTalla().getMex() : null, "codigoBarras", a.getCodigoBarras(),
                "existencia", ex, "minima", a.getCantidadMinima(), "maxima", a.getCantidadMaxima(), "bajoMinimo", bajo,
                "granel", p != null && p.getEsGranel());
    }

    private static Producto productoDe(AlmacenProducto a) {
        return a != null && a.getIdProductoColorTipoMaterial() != null ? a.getIdProductoColorTipoMaterial().getIdProducto() : null;
    }

    private List<Map<String, Object>> agrupar(String jpql, List<Tienda> ts, Date[] rango) {
        List<Map<String, Object>> r = new ArrayList<>();
        for (Object[] o : em.createQuery(jpql, Object[].class).setParameter("ts", ts).setParameter("d", rango[0])
                .setParameter("h", rango[1]).getResultList()) {
            r.add(mapa("etiqueta", String.valueOf(o[0]), "num", ((Number) o[1]).longValue(), "total", ((Number) o[2]).doubleValue()));
        }
        return r;
    }

    /** [inicio, fin) — por omisión los últimos 7 días; máximo 92 días. Fechas "yyyy-MM-dd". */
    static Date[] rango(String desde, String hasta) {
        try {
            LocalDate h = hasta == null || hasta.isEmpty() ? LocalDate.now() : LocalDate.parse(hasta);
            LocalDate d = desde == null || desde.isEmpty() ? h.minusDays(6) : LocalDate.parse(desde);
            if (d.isAfter(h)) {
                throw new ApiException(400, "rango_invalido", "La fecha inicial es posterior a la final");
            }
            if (java.time.temporal.ChronoUnit.DAYS.between(d, h) > RANGO_MAX_DIAS) {
                throw new ApiException(400, "rango_invalido", "El rango máximo es de " + RANGO_MAX_DIAS + " días");
            }
            ZoneId z = ZoneId.systemDefault();
            return new Date[]{Date.from(d.atStartOfDay(z).toInstant()), Date.from(h.plusDays(1).atStartOfDay(z).toInstant())};
        } catch (java.time.format.DateTimeParseException e) {
            throw new ApiException(400, "fecha_invalida", "Use el formato yyyy-MM-dd");
        }
    }

    private static int tamano(int tam) {
        return tam <= 0 ? 30 : Math.min(tam, TAM_MAX);
    }

    static String fechaHora(Date d) {
        return d == null ? null : new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX").format(d);
    }

    static String fecha(Date d) {
        return d == null ? null : new SimpleDateFormat("yyyy-MM-dd").format(d);
    }

    static Map<String, Object> mapa(Object... kv) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i + 1 < kv.length; i += 2) {
            m.put((String) kv[i], kv[i + 1]);
        }
        return m;
    }
}