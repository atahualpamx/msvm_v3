package com.misistemavendemas.bean;

import com.misistemavendemas.analisis.AnalisisInventario;
import com.misistemavendemas.analisis.AnalisisInventario.Alerta;
import com.misistemavendemas.analisis.AnalisisInventario.ResumenProducto;
import com.misistemavendemas.analisis.AnalisisInventario.Sku;
import com.misistemavendemas.entities.AlmacenProducto;
import com.misistemavendemas.entities.Linea;
import com.misistemavendemas.entities.Marca;
import com.misistemavendemas.entities.Tienda;
import com.misistemavendemas.entities.Usuario;
import com.misistemavendemas.util.MyUtil;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import jakarta.annotation.PostConstruct;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.ExternalContext;
import jakarta.faces.context.FacesContext;
import jakarta.faces.model.SelectItem;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import jakarta.servlet.http.HttpSession;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

/**
 * Panel de decisión de salidas de producto: indicadores, ABC, rotación, alertas de quiebre, productos sin
 * movimiento y proyección de ventas. Solo lee datos (consultas agregadas); los cálculos viven en
 * {@link AnalisisInventario}.
 *
 * @author AtahualpaCreativo
 */
@Named(value = "salidaBean")
@ViewScoped
public class SalidaBean implements Serializable {

    private static final long serialVersionUID = 1L;
    private static final Logger LOG = Logger.getLogger(SalidaBean.class.getCanonicalName());
    private static final long DIA_MS = 86_400_000L;
    private static final String[] MESES = {"Ene", "Feb", "Mar", "Abr", "May", "Jun", "Jul", "Ago", "Sep", "Oct", "Nov", "Dic"};
    private static final String COLOR_PRIMARIO = "rgba(37, 99, 235, 0.75)";
    private static final String COLOR_SECUNDARIO = "rgba(234, 88, 12, 0.85)";
    private static final String COLOR_VERDE = "rgba(22, 163, 74, 0.80)";
    private static final String COLOR_GRIS = "rgba(148, 163, 184, 0.80)";

    @PersistenceContext(unitName = "amx-corePU")
    private EntityManager em;
    @Inject
    private ConfiguracionBean configuracionBean;

    private Usuario usuario;
    private Tienda tienda;
    private Date fechaActual;

    // ---- filtros
    private List<Date> lstRango;
    private Integer idMarca;
    private Integer idLinea;
    private List<SelectItem> lstMarcas = new ArrayList<>();
    private List<SelectItem> lstLineas = new ArrayList<>();
    private int diasReposicion = 15;
    private int diasSeguridad = 7;
    private int diasSinMovimiento = 60;
    private int topN = 10;
    private int mesesHistoria = 12;
    private int mesesProyectado = 6;
    private String metricaProy = "INGRESO";
    private int pc1 = 2;
    private int pc2 = 2;
    private int pc3 = 2;

    // ---- indicadores
    private boolean consultado;
    private int diasPeriodo;
    private double kpiIngreso;
    private double kpiIngresoPrevio;
    private long kpiVentas;
    private long kpiVentasPrevio;
    private double kpiTicket;
    private Double kpiVariacionIngreso;
    private Double kpiCobertura;
    private int kpiAgotados;
    private int kpiEnRiesgo;
    private int kpiSinMovimiento;
    private int kpiProductosClaseA;

    // ---- tablas
    private List<ResumenProducto> lstProductos = new ArrayList<>();
    private List<ResumenProducto> lstSinMovimiento = new ArrayList<>();
    private List<Alerta> lstAlertas = new ArrayList<>();

    // ---- gráficas (PrimeFaces 16: <p:chart value="..."> recibe el JSON de configuración de Chart.js)
    private String modeloVentasMes;
    private String modeloPareto;
    private String modeloRotacion;
    private String modeloAbc;
    private String modeloProyeccion;

    public SalidaBean() {
    }

    @PostConstruct
    public void init() {
        try {
            FacesContext fc = FacesContext.getCurrentInstance();
            ExternalContext ec = fc.getExternalContext();
            HttpSession session = (HttpSession) ec.getSession(false);
            this.usuario = session == null ? null : (Usuario) session.getAttribute("amxUsr");
            if (this.usuario != null) {
                List<Tienda> tiendas = this.em.createQuery("SELECT t.idTienda FROM EmpleadoTienda t "
                        + "WHERE t.idEmpleado = :idEmpleado AND t.baja = false", Tienda.class)
                        .setParameter("idEmpleado", this.usuario.getIdEmpleado())
                        .setMaxResults(1)
                        .getResultList();
                this.tienda = tiendas.isEmpty() ? null : tiendas.get(0);
            }
            this.fechaActual = MyUtil.convertirToDate(configuracionBean.getConfigurationDateTime());
            this.lstRango = new ArrayList<>();
            this.lstRango.add(new Date(this.fechaActual.getTime() - 29 * DIA_MS));
            this.lstRango.add(this.fechaActual);
            cargarFiltros();
            if (this.tienda == null) {
                FacesContext.getCurrentInstance().addMessage(null, new FacesMessage(FacesMessage.SEVERITY_WARN,
                        "Sin tienda asignada", "El usuario no tiene una tienda activa; no hay datos que analizar."));
                return;
            }
            consultar();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, "Error al iniciar el panel de salidas", ee);
        }
    }

    private void cargarFiltros() {
        this.lstMarcas = new ArrayList<>();
        this.lstLineas = new ArrayList<>();
        if (this.tienda == null || this.tienda.getIdEmpresa() == null) {
            return;
        }
        for (Marca m : this.em.createQuery("SELECT m FROM Marca m WHERE m.baja = false AND m.idEmpresa = :emp ORDER BY m.nombre", Marca.class)
                .setParameter("emp", this.tienda.getIdEmpresa()).getResultList()) {
            this.lstMarcas.add(new SelectItem(m.getIdMarca(), m.getNombre()));
        }
        for (Linea l : this.em.createQuery("SELECT l FROM Linea l WHERE l.baja = false AND l.idEmpresa = :emp ORDER BY l.descripcion", Linea.class)
                .setParameter("emp", this.tienda.getIdEmpresa()).getResultList()) {
            this.lstLineas.add(new SelectItem(l.getIdLinea(), l.getDescripcion()));
        }
    }

    // ------------------------------------------------------------------ consulta principal

    /** Recalcula todo el panel con los filtros vigentes. */
    public void consultar() {
        if (this.tienda == null) {
            return;
        }
        try {
            validarParametros();
            Date inicio = inicioDelDia(rangoInicio());
            Date fin = finDelDia(rangoFin());
            this.diasPeriodo = (int) Math.max(1, Math.round((fin.getTime() - inicio.getTime()) / (double) DIA_MS));

            calcularIndicadoresVentas(inicio, fin);

            List<Sku> skus = cargarSkus(inicio, fin);
            this.lstProductos = AnalisisInventario.agruparPorProducto(skus, this.diasPeriodo);
            this.lstSinMovimiento = AnalisisInventario.sinMovimiento(this.lstProductos, fin, this.diasSinMovimiento);
            this.lstAlertas = AnalisisInventario.alertasQuiebre(skus, this.diasPeriodo, this.diasReposicion, this.diasSeguridad);

            calcularIndicadoresInventario();
            construirGraficas(fin);
            this.consultado = true;
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, "Error al consultar el panel de salidas", ee);
            FacesContext.getCurrentInstance().addMessage(null, new FacesMessage(FacesMessage.SEVERITY_ERROR,
                    "No se pudo calcular el panel", "Intente de nuevo; si persiste, revise el registro del servidor."));
        }
    }

    private void validarParametros() {
        this.diasReposicion = limitar(this.diasReposicion, 1, 365);
        this.diasSeguridad = limitar(this.diasSeguridad, 0, 365);
        this.diasSinMovimiento = limitar(this.diasSinMovimiento, 7, 730);
        this.topN = limitar(this.topN, 3, 30);
        this.mesesHistoria = limitar(this.mesesHistoria, 3, 60);
        this.mesesProyectado = limitar(this.mesesProyectado, 1, 24);
        if (!"UNIDADES".equals(this.metricaProy)) {
            this.metricaProy = "INGRESO";
        }
    }

    private static int limitar(int valor, int min, int max) {
        return Math.max(min, Math.min(max, valor));
    }

    private Date rangoInicio() {
        return (this.lstRango == null || this.lstRango.isEmpty() || this.lstRango.get(0) == null)
                ? new Date(this.fechaActual.getTime() - 29 * DIA_MS) : this.lstRango.get(0);
    }

    private Date rangoFin() {
        // Con un solo día seleccionado el segundo valor llega null: se analiza ese día
        return (this.lstRango == null || this.lstRango.size() < 2 || this.lstRango.get(1) == null)
                ? rangoInicio() : this.lstRango.get(1);
    }

    private static Date inicioDelDia(Date d) {
        Calendar c = Calendar.getInstance();
        c.setTime(d);
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTime();
    }

    private static Date finDelDia(Date d) {
        Calendar c = Calendar.getInstance();
        c.setTime(d);
        c.set(Calendar.HOUR_OF_DAY, 23);
        c.set(Calendar.MINUTE, 59);
        c.set(Calendar.SECOND, 59);
        c.set(Calendar.MILLISECOND, 999);
        return c.getTime();
    }

    // ---------------------------------------------------------------------- datos

    private void calcularIndicadoresVentas(Date inicio, Date fin) {
        double[] actual = totalVentas(inicio, fin);
        Date finPrevio = new Date(inicio.getTime() - 1);
        Date inicioPrevio = inicioDelDia(new Date(inicio.getTime() - (long) this.diasPeriodo * DIA_MS));
        double[] previo = totalVentas(inicioPrevio, finPrevio);
        this.kpiIngreso = actual[0];
        this.kpiVentas = (long) actual[1];
        this.kpiIngresoPrevio = previo[0];
        this.kpiVentasPrevio = (long) previo[1];
        this.kpiTicket = this.kpiVentas > 0 ? this.kpiIngreso / this.kpiVentas : 0d;
        this.kpiVariacionIngreso = AnalisisInventario.variacionPorcentual(this.kpiIngreso, this.kpiIngresoPrevio);
    }

    private double[] totalVentas(Date inicio, Date fin) {
        Object[] fila = (Object[]) this.em.createQuery("SELECT COALESCE(SUM(v.total), 0), COUNT(v) FROM Venta v "
                + "WHERE v.baja = false AND v.idTienda = :tienda AND v.fechaVenta BETWEEN :inicio AND :fin")
                .setParameter("tienda", this.tienda)
                .setParameter("inicio", inicio)
                .setParameter("fin", fin)
                .getSingleResult();
        return new double[]{((Number) fila[0]).doubleValue(), ((Number) fila[1]).doubleValue()};
    }

    /** Existencias de la tienda (con los filtros de marca y línea) cruzadas con lo vendido en el periodo. */
    private List<Sku> cargarSkus(Date inicio, Date fin) {
        StringBuilder jpql = new StringBuilder("SELECT ap FROM AlmacenProducto ap "
                + "JOIN FETCH ap.idProductoColorTipoMaterial pctm "
                + "JOIN FETCH pctm.idProducto p "
                + "LEFT JOIN FETCH p.idMarca "
                + "LEFT JOIN FETCH pctm.idColor "
                + "LEFT JOIN FETCH ap.idTalla "
                + "WHERE ap.baja = false AND ap.idAlmacen.baja = false AND ap.idAlmacen.idTienda = :tienda");
        if (this.idMarca != null) {
            jpql.append(" AND p.idMarca.idMarca = :idMarca");
        }
        if (this.idLinea != null) {
            jpql.append(" AND p.idLinea.idLinea = :idLinea");
        }
        Query q = this.em.createQuery(jpql.toString(), AlmacenProducto.class).setParameter("tienda", this.tienda);
        if (this.idMarca != null) {
            q.setParameter("idMarca", this.idMarca);
        }
        if (this.idLinea != null) {
            q.setParameter("idLinea", this.idLinea);
        }
        @SuppressWarnings("unchecked")
        List<AlmacenProducto> existencias = q.getResultList();

        Map<Integer, double[]> vendido = new HashMap<>();
        for (Object[] r : ventasPorSku(inicio, fin)) {
            vendido.put(((Number) r[0]).intValue(), new double[]{num(r[1]), num(r[2])});
        }
        Map<Integer, Date> ultimas = new HashMap<>();
        for (Object[] r : ultimaVentaPorSku(new Date(fin.getTime() - 400 * DIA_MS), fin)) {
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

    @SuppressWarnings("unchecked")
    private List<Object[]> ventasPorSku(Date inicio, Date fin) {
        return this.em.createQuery("SELECT ap.idAlmacenProducto, SUM(vp.cantidad), "
                + "SUM(vp.costoProducto * vp.cantidad - COALESCE(vp.descuentoPromocion, 0)) "
                + "FROM VentaProducto vp JOIN vp.idAlmacenProducto ap "
                + "WHERE vp.baja = false AND vp.idVenta.baja = false AND vp.idVenta.idTienda = :tienda "
                + "AND vp.idVenta.fechaVenta BETWEEN :inicio AND :fin "
                + "GROUP BY ap.idAlmacenProducto")
                .setParameter("tienda", this.tienda)
                .setParameter("inicio", inicio)
                .setParameter("fin", fin)
                .getResultList();
    }

    /**
     * Fecha de la última venta de cada SKU. Es SQL nativo a propósito: con MAX(fechaVenta) en JPQL el driver de MySQL
     * devuelve LocalDateTime y EclipseLink 2.7 no lo convierte a java.util.Date (ConversionException).
     */
    @SuppressWarnings("unchecked")
    private List<Object[]> ultimaVentaPorSku(Date desde, Date fin) {
        return this.em.createNativeQuery("SELECT vp.idAlmacenProducto, MAX(v.fechaVenta) "
                + "FROM VentaProducto vp INNER JOIN Venta v ON v.idVenta = vp.idVenta "
                + "WHERE vp.baja = 0 AND v.baja = 0 AND v.idTienda = ? AND v.fechaVenta BETWEEN ? AND ? "
                + "GROUP BY vp.idAlmacenProducto")
                .setParameter(1, this.tienda.getIdTienda())
                .setParameter(2, desde, jakarta.persistence.TemporalType.TIMESTAMP)
                .setParameter(3, fin, jakarta.persistence.TemporalType.TIMESTAMP)
                .getResultList();
    }

    /** Convierte lo que devuelva el driver (Timestamp, Date o LocalDateTime) a java.util.Date. */
    private static Date fechaDe(Object valor) {
        if (valor == null) {
            return null;
        }
        if (valor instanceof Date) {
            return new Date(((Date) valor).getTime());
        }
        if (valor instanceof java.time.LocalDateTime) {
            return Date.from(((java.time.LocalDateTime) valor).atZone(java.time.ZoneId.systemDefault()).toInstant());
        }
        if (valor instanceof java.time.LocalDate) {
            return Date.from(((java.time.LocalDate) valor).atStartOfDay(java.time.ZoneId.systemDefault()).toInstant());
        }
        return null;
    }

    /** Serie mensual de toda la tienda; índice 0 = mes más antiguo. Los meses sin ventas quedan en 0. */
    private double[][] historiaMensual(Date desde, Date hasta, int meses) {
        Calendar c = Calendar.getInstance();
        c.setTime(desde);
        int anio0 = c.get(Calendar.YEAR);
        int mes0 = c.get(Calendar.MONTH);
        double[] ingreso = new double[meses];
        double[] unidades = new double[meses];

        @SuppressWarnings("unchecked")
        List<Object[]> ing = this.em.createQuery("SELECT FUNCTION('YEAR', v.fechaVenta), FUNCTION('MONTH', v.fechaVenta), SUM(v.total) "
                + "FROM Venta v WHERE v.baja = false AND v.idTienda = :tienda AND v.fechaVenta BETWEEN :desde AND :hasta "
                + "GROUP BY FUNCTION('YEAR', v.fechaVenta), FUNCTION('MONTH', v.fechaVenta)")
                .setParameter("tienda", this.tienda).setParameter("desde", desde).setParameter("hasta", hasta).getResultList();
        for (Object[] r : ing) {
            int idx = (((Number) r[0]).intValue() - anio0) * 12 + (((Number) r[1]).intValue() - 1 - mes0);
            if (idx >= 0 && idx < meses) {
                ingreso[idx] = num(r[2]);
            }
        }
        @SuppressWarnings("unchecked")
        List<Object[]> uni = this.em.createQuery("SELECT FUNCTION('YEAR', vp.idVenta.fechaVenta), FUNCTION('MONTH', vp.idVenta.fechaVenta), SUM(vp.cantidad) "
                + "FROM VentaProducto vp WHERE vp.baja = false AND vp.idVenta.baja = false AND vp.idVenta.idTienda = :tienda "
                + "AND vp.idVenta.fechaVenta BETWEEN :desde AND :hasta "
                + "GROUP BY FUNCTION('YEAR', vp.idVenta.fechaVenta), FUNCTION('MONTH', vp.idVenta.fechaVenta)")
                .setParameter("tienda", this.tienda).setParameter("desde", desde).setParameter("hasta", hasta).getResultList();
        for (Object[] r : uni) {
            int idx = (((Number) r[0]).intValue() - anio0) * 12 + (((Number) r[1]).intValue() - 1 - mes0);
            if (idx >= 0 && idx < meses) {
                unidades[idx] = num(r[2]);
            }
        }
        return new double[][]{ingreso, unidades};
    }

    private static double num(Object o) {
        return o == null ? 0d : ((Number) o).doubleValue();
    }

    private void calcularIndicadoresInventario() {
        this.kpiAgotados = 0;
        this.kpiEnRiesgo = 0;
        for (Alerta a : this.lstAlertas) {
            if ("AGOTADO".equals(a.nivel)) {
                this.kpiAgotados++;
            } else {
                this.kpiEnRiesgo++;
            }
        }
        this.kpiSinMovimiento = this.lstSinMovimiento.size();
        this.kpiProductosClaseA = 0;
        double sumaDias = 0d;
        int conDias = 0;
        for (ResumenProducto r : this.lstProductos) {
            if (AnalisisInventario.CLASE_A.equals(r.clase)) {
                this.kpiProductosClaseA++;
            }
            if (r.diasInventario != null) {
                sumaDias += r.diasInventario;
                conDias++;
            }
        }
        this.kpiCobertura = conDias == 0 ? null : sumaDias / conDias;
    }

    // -------------------------------------------------------------------- gráficas

    private void construirGraficas(Date fin) {
        construirPareto();
        construirRotacion();
        construirAbc();
        construirHistoriaYProyeccion();
    }

    private static List<Object> nCopias(int n, Object v) {
        List<Object> l = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            l.add(v);
        }
        return l;
    }

    private static List<String> colores(int n, String color) {
        List<String> l = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            l.add(color);
        }
        return l;
    }

    // ---- Constructores del JSON de Chart.js 4 (reemplazan org.primefaces.model.charts, eliminado en PrimeFaces 16)

    private static final ObjectMapper JSON = new ObjectMapper();

    private static ArrayNode numeros(List<?> valores) {
        ArrayNode a = JSON.createArrayNode();
        for (Object v : valores) {
            if (v == null) {
                a.addNull();
            } else if (v instanceof Number) {
                double d = ((Number) v).doubleValue();
                if (Double.isNaN(d) || Double.isInfinite(d)) {
                    a.addNull();
                } else {
                    a.add(d);
                }
            } else {
                a.add(v.toString());
            }
        }
        return a;
    }

    private static ArrayNode textos(List<String> valores) {
        ArrayNode a = JSON.createArrayNode();
        for (String v : valores) {
            a.add(v);
        }
        return a;
    }

    /** Eje numérico de Chart.js 4: la clave del objeto "scales" es el id que usa yAxisID en cada conjunto de datos. */
    private static ObjectNode eje(String posicion, boolean cero) {
        ObjectNode e = JSON.createObjectNode();
        e.put("type", "linear");
        e.put("position", posicion);
        e.put("beginAtZero", cero);
        return e;
    }

    /** Conjunto de datos; tipo = "bar" o "line" (permite combinar barras y línea). El eje puede ser null. */
    private static ObjectNode conjunto(String tipo, String etiqueta, List<?> datos, String eje) {
        ObjectNode ds = JSON.createObjectNode();
        ds.put("type", tipo);
        ds.put("label", etiqueta);
        ds.set("data", numeros(datos));
        if (eje != null) {
            ds.put("yAxisID", eje);
        }
        return ds;
    }

    private static ObjectNode opciones(String titulo, ObjectNode escalas) {
        ObjectNode o = JSON.createObjectNode();
        o.put("responsive", true);
        ObjectNode t = o.putObject("plugins").putObject("title");
        t.put("display", true);
        t.put("text", titulo);
        if (escalas != null) {
            o.set("scales", escalas);
        }
        return o;
    }

    /** Arma la configuración completa (type + data + options) y la devuelve como JSON para &lt;p:chart value&gt;. */
    private static String grafica(String tipo, List<String> etiquetas, ArrayNode conjuntos, ObjectNode opciones) {
        ObjectNode raiz = JSON.createObjectNode();
        raiz.put("type", tipo);
        ObjectNode data = raiz.putObject("data");
        data.set("labels", textos(etiquetas));
        data.set("datasets", conjuntos);
        if (opciones != null) {
            raiz.set("options", opciones);
        }
        return raiz.toString();
    }

    /** Pareto: ingreso por producto (barras) y porcentaje acumulado (línea). */
    private void construirPareto() {
        int n = Math.min(this.topN, this.lstProductos.size());
        List<String> etiquetas = new ArrayList<>();
        List<Number> ingresos = new ArrayList<>();
        List<Object> acumulado = new ArrayList<>();
        List<String> fondos = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            ResumenProducto r = this.lstProductos.get(i);
            etiquetas.add(r.getEtiqueta());
            ingresos.add(Math.round(r.ingreso * 100) / 100d);
            acumulado.add(Math.round(r.porcentajeAcumulado * 1000) / 10d);
            fondos.add(AnalisisInventario.CLASE_A.equals(r.clase) ? COLOR_PRIMARIO
                    : (AnalisisInventario.CLASE_B.equals(r.clase) ? COLOR_VERDE : COLOR_GRIS));
        }
        ArrayNode conjuntos = JSON.createArrayNode();
        ObjectNode barras = conjunto("bar", "Ingreso del periodo", ingresos, "y1");
        barras.set("backgroundColor", textos(fondos));
        conjuntos.add(barras);

        ObjectNode linea = conjunto("line", "% acumulado", acumulado, "y2");
        linea.put("borderColor", COLOR_SECUNDARIO);
        linea.put("backgroundColor", COLOR_SECUNDARIO);
        linea.put("fill", false);
        linea.put("tension", 0.1);
        conjuntos.add(linea);

        ObjectNode escalas = JSON.createObjectNode();
        escalas.set("y1", eje("left", true));
        escalas.set("y2", eje("right", true));
        this.modeloPareto = grafica("bar", etiquetas, conjuntos,
                opciones("Pareto de ingresos: top " + n + " productos (azul = clase A, verde = B, gris = C)", escalas));
    }

    /** Venta vs existencia de los productos que más se venden, con los días de inventario que les quedan. */
    private void construirRotacion() {
        List<ResumenProducto> orden = new ArrayList<>(this.lstProductos);
        orden.sort((a, b) -> Double.compare(b.unidades, a.unidades));
        int n = Math.min(this.topN, orden.size());
        List<String> etiquetas = new ArrayList<>();
        List<Object> vendidas = new ArrayList<>();
        List<Object> existencias = new ArrayList<>();
        List<Object> dias = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            ResumenProducto r = orden.get(i);
            etiquetas.add(r.getEtiqueta());
            vendidas.add(r.unidades);
            existencias.add(r.existencia);
            dias.add(r.diasInventario == null ? null : Math.round(r.diasInventario * 10) / 10d);
        }
        ArrayNode conjuntos = JSON.createArrayNode();
        ObjectNode bv = conjunto("bar", "Unidades vendidas", vendidas, "y1");
        bv.set("backgroundColor", textos(colores(n, COLOR_PRIMARIO)));
        conjuntos.add(bv);

        ObjectNode be = conjunto("bar", "Existencia actual", existencias, "y1");
        be.set("backgroundColor", textos(colores(n, COLOR_GRIS)));
        conjuntos.add(be);

        ObjectNode ld = conjunto("line", "Días de inventario", dias, "y2");
        ld.put("borderColor", COLOR_SECUNDARIO);
        ld.put("backgroundColor", COLOR_SECUNDARIO);
        ld.put("fill", false);
        ld.put("showLine", false);
        conjuntos.add(ld);

        ObjectNode escalas = JSON.createObjectNode();
        escalas.set("y1", eje("left", true));
        escalas.set("y2", eje("right", true));
        this.modeloRotacion = grafica("bar", etiquetas, conjuntos,
                opciones("Venta vs existencia: top " + n + " por unidades vendidas", escalas));
    }

    /** Cantidad de productos por clase (A concentra el 80 % del ingreso con pocos productos). */
    private void construirAbc() {
        int a = 0, b = 0, c = 0, s = 0;
        for (ResumenProducto r : this.lstProductos) {
            switch (r.clase) {
                case AnalisisInventario.CLASE_A: a++; break;
                case AnalisisInventario.CLASE_B: b++; break;
                case AnalisisInventario.CLASE_C: c++; break;
                default: s++;
            }
        }
        List<Number> valores = new ArrayList<>();
        valores.add(a);
        valores.add(b);
        valores.add(c);
        valores.add(s);
        List<String> fondos = new ArrayList<>();
        fondos.add(COLOR_PRIMARIO);
        fondos.add(COLOR_VERDE);
        fondos.add(COLOR_SECUNDARIO);
        fondos.add(COLOR_GRIS);
        ObjectNode ds = JSON.createObjectNode();
        ds.set("data", numeros(valores));
        ds.set("backgroundColor", textos(fondos));
        ArrayNode conjuntos = JSON.createArrayNode();
        conjuntos.add(ds);
        List<String> etiquetas = new ArrayList<>();
        etiquetas.add("A (80 % del ingreso)");
        etiquetas.add("B (15 %)");
        etiquetas.add("C (5 %)");
        etiquetas.add("Sin ventas en el periodo");
        this.modeloAbc = grafica("doughnut", etiquetas, conjuntos, null);
    }

    /** Historia de los últimos meses completos y proyección (tendencia + escenario con % de crecimiento). */
    private void construirHistoriaYProyeccion() {
        Calendar cal = Calendar.getInstance();
        cal.setTime(this.fechaActual);
        cal.set(Calendar.DAY_OF_MONTH, 1);
        // El mes en curso está incompleto y sesgaría la tendencia: la historia termina el mes anterior
        Date finHistoria = new Date(inicioDelDia(cal.getTime()).getTime() - 1);
        cal.add(Calendar.MONTH, -this.mesesHistoria);
        Date desde = inicioDelDia(cal.getTime());
        int mesPrimero = cal.get(Calendar.MONTH) + 1;
        int anioPrimero = cal.get(Calendar.YEAR);

        double[][] hist = historiaMensual(desde, finHistoria, this.mesesHistoria);
        double[] serie = "UNIDADES".equals(this.metricaProy) ? hist[1] : hist[0];
        double[] otra = "UNIDADES".equals(this.metricaProy) ? hist[0] : hist[1];

        // --- ventas por mes (ingreso en barras, unidades en línea)
        List<String> etiquetas = new ArrayList<>();
        for (int i = 0; i < this.mesesHistoria; i++) {
            int m = (mesPrimero - 1 + i) % 12;
            int y = anioPrimero + (mesPrimero - 1 + i) / 12;
            etiquetas.add(MESES[m] + " " + y);
        }
        List<Object> li = new ArrayList<>();
        List<Object> lu = new ArrayList<>();
        for (int i = 0; i < this.mesesHistoria; i++) {
            li.add(Math.round(hist[0][i] * 100) / 100d);
            lu.add(hist[1][i]);
        }
        ArrayNode cm = JSON.createArrayNode();
        ObjectNode bi = conjunto("bar", "Ingresos", li, "y1");
        bi.set("backgroundColor", textos(colores(this.mesesHistoria, COLOR_PRIMARIO)));
        cm.add(bi);
        ObjectNode lineaU = conjunto("line", "Unidades", lu, "y2");
        lineaU.put("borderColor", COLOR_SECUNDARIO);
        lineaU.put("backgroundColor", COLOR_SECUNDARIO);
        lineaU.put("fill", false);
        lineaU.put("tension", 0.1);
        cm.add(lineaU);
        ObjectNode sm = JSON.createObjectNode();
        sm.set("y1", eje("left", true));
        sm.set("y2", eje("right", true));
        this.modeloVentasMes = grafica("bar", etiquetas, cm, opciones("Ventas mensuales de la tienda (meses completos)", sm));

        // --- proyección
        double[] tendencia = AnalisisInventario.pronosticar(serie, mesPrimero, this.mesesProyectado);
        double ultimoReal = serie.length == 0 ? 0d : serie[serie.length - 1];
        double[] escenario = AnalisisInventario.escenarioPorEtapas(ultimoReal, this.mesesProyectado, this.pc1, this.pc2, this.pc3);

        List<String> etq = new ArrayList<>(etiquetas);
        for (int i = 0; i < this.mesesProyectado; i++) {
            int idx = this.mesesHistoria + i;
            int m = (mesPrimero - 1 + idx) % 12;
            int y = anioPrimero + (mesPrimero - 1 + idx) / 12;
            etq.add(MESES[m] + " " + y);
        }
        List<Object> real = new ArrayList<>();
        List<Object> tend = new ArrayList<>();
        List<Object> esc = new ArrayList<>();
        for (int i = 0; i < this.mesesHistoria; i++) {
            real.add(redondear(serie[i]));
            // Se une la línea punteada con el último dato real para que no quede un hueco visual
            Object puente = i == this.mesesHistoria - 1 ? (Object) redondear(serie[i]) : null;
            tend.add(puente);
            esc.add(puente);
        }
        for (int i = 0; i < this.mesesProyectado; i++) {
            real.add(null);
            tend.add(redondear(tendencia[i]));
            esc.add(redondear(escenario[i]));
        }
        ArrayNode cp = JSON.createArrayNode();
        cp.add(lineaSimple("INGRESO".equals(this.metricaProy) ? "Ingresos reales" : "Unidades reales", real, COLOR_PRIMARIO, false));
        cp.add(lineaSimple(otra.length >= 24 ? "Pronóstico (tendencia + estacionalidad)" : "Pronóstico (tendencia)", tend, COLOR_VERDE, true));
        cp.add(lineaSimple("Escenario con tus % de crecimiento", esc, COLOR_SECUNDARIO, true));
        ObjectNode sp = JSON.createObjectNode();
        sp.set("y", eje("left", true));
        this.modeloProyeccion = grafica("line", etq, cp,
                opciones("Proyección de " + ("INGRESO".equals(this.metricaProy) ? "ingresos" : "unidades") + " a " + this.mesesProyectado + " meses", sp));
    }

    private static double redondear(double v) {
        return Math.round(v * 100) / 100d;
    }

    private static ObjectNode lineaSimple(String etiqueta, List<Object> datos, String color, boolean punteada) {
        ObjectNode ds = conjunto("line", etiqueta, datos, null);
        ds.put("borderColor", color);
        ds.put("backgroundColor", color);
        ds.put("fill", false);
        ds.put("tension", 0.15);
        if (punteada) {
            ds.putArray("borderDash").add(6).add(4);
        }
        return ds;
    }

    // ------------------------------------------------------------------ presentación

    /** Estilo de la fila de la tabla de alertas. */
    public String claseNivel(String nivel) {
        if ("AGOTADO".equals(nivel)) {
            return "amx-nivel-agotado";
        }
        return "CRITICO".equals(nivel) ? "amx-nivel-critico" : "amx-nivel-bajo";
    }

    public boolean isTieneTienda() {
        return this.tienda != null;
    }

    public String getNombreTienda() {
        return this.tienda == null ? "" : this.tienda.getNombre();
    }

    // ------------------------------------------------------------------ getters/setters

    public Date getFechaActual() { return fechaActual; }
    public void setFechaActual(Date fechaActual) { this.fechaActual = fechaActual; }
    public List<Date> getLstRango() { return lstRango; }
    public void setLstRango(List<Date> lstRango) { this.lstRango = lstRango; }
    public Integer getIdMarca() { return idMarca; }
    public void setIdMarca(Integer idMarca) { this.idMarca = idMarca; }
    public Integer getIdLinea() { return idLinea; }
    public void setIdLinea(Integer idLinea) { this.idLinea = idLinea; }
    public List<SelectItem> getLstMarcas() { return lstMarcas; }
    public List<SelectItem> getLstLineas() { return lstLineas; }
    public int getDiasReposicion() { return diasReposicion; }
    public void setDiasReposicion(int diasReposicion) { this.diasReposicion = diasReposicion; }
    public int getDiasSeguridad() { return diasSeguridad; }
    public void setDiasSeguridad(int diasSeguridad) { this.diasSeguridad = diasSeguridad; }
    public int getDiasSinMovimiento() { return diasSinMovimiento; }
    public void setDiasSinMovimiento(int diasSinMovimiento) { this.diasSinMovimiento = diasSinMovimiento; }
    public int getTopN() { return topN; }
    public void setTopN(int topN) { this.topN = topN; }
    public int getMesesHistoria() { return mesesHistoria; }
    public void setMesesHistoria(int mesesHistoria) { this.mesesHistoria = mesesHistoria; }
    public int getMesesProyectado() { return mesesProyectado; }
    public void setMesesProyectado(int mesesProyectado) { this.mesesProyectado = mesesProyectado; }
    public String getMetricaProy() { return metricaProy; }
    public void setMetricaProy(String metricaProy) { this.metricaProy = metricaProy; }
    public int getPc1() { return pc1; }
    public void setPc1(int pc1) { this.pc1 = pc1; }
    public int getPc2() { return pc2; }
    public void setPc2(int pc2) { this.pc2 = pc2; }
    public int getPc3() { return pc3; }
    public void setPc3(int pc3) { this.pc3 = pc3; }
    public boolean isConsultado() { return consultado; }
    public int getDiasPeriodo() { return diasPeriodo; }
    public double getKpiIngreso() { return kpiIngreso; }
    public double getKpiIngresoPrevio() { return kpiIngresoPrevio; }
    public long getKpiVentas() { return kpiVentas; }
    public long getKpiVentasPrevio() { return kpiVentasPrevio; }
    public double getKpiTicket() { return kpiTicket; }
    public Double getKpiVariacionIngreso() { return kpiVariacionIngreso; }
    public Double getKpiCobertura() { return kpiCobertura; }
    public int getKpiAgotados() { return kpiAgotados; }
    public int getKpiEnRiesgo() { return kpiEnRiesgo; }
    public int getKpiSinMovimiento() { return kpiSinMovimiento; }
    public int getKpiProductosClaseA() { return kpiProductosClaseA; }
    public List<ResumenProducto> getLstProductos() { return lstProductos; }
    public List<ResumenProducto> getLstSinMovimiento() { return lstSinMovimiento; }
    public List<Alerta> getLstAlertas() { return lstAlertas; }
    public String getModeloVentasMes() { return modeloVentasMes; }
    public String getModeloPareto() { return modeloPareto; }
    public String getModeloRotacion() { return modeloRotacion; }
    public String getModeloAbc() { return modeloAbc; }
    public String getModeloProyeccion() { return modeloProyeccion; }
}