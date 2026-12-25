package com.misistemavendemas.services;

import com.misistemavendemas.entities.AjusteAlmacen;
import com.misistemavendemas.entities.Almacen;
import com.misistemavendemas.entities.AlmacenProducto;
import com.misistemavendemas.entities.Devolucion;
import com.misistemavendemas.entities.DevolucionDetalle;
import com.misistemavendemas.entities.Entrada;
import com.misistemavendemas.entities.EntradaProducto;
import com.misistemavendemas.entities.InventarioAlmacenProducto;
import com.misistemavendemas.entities.PedidoEnLinea;
import com.misistemavendemas.entities.PedidoEnLineaDetalle;
import com.misistemavendemas.entities.TipoEntrada;
import com.misistemavendemas.entities.Transferencia;
import com.misistemavendemas.entities.TransferenciaDetalle;
import com.misistemavendemas.entities.Usuario;
import com.misistemavendemas.entities.Venta;
import com.misistemavendemas.entities.VentaProducto;
import com.misistemavendemas.util.MyUtil;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.logging.Level;
import java.util.logging.Logger;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;

/**
 * Único punto donde se modifica la existencia de AlmacenProducto.
 *
 * Reglas:
 *  - Corre en la MISMA transacción del llamador (REQUIRED): si la venta, la transferencia o la
 *    entrada se revierte, el movimiento de inventario también. Si no hay transacción, abre una.
 *  - Cada renglón se bloquea (SELECT ... FOR UPDATE) y se lee de la base antes de sumar o restar,
 *    así dos cajas que venden el mismo producto a la vez no se pisan la existencia.
 *  - Los renglones se procesan siempre en orden de id para evitar interbloqueos (deadlocks).
 *  - Variables opcionales (entorno o propiedad de sistema):
 *      AMX_PERMITIR_STOCK_NEGATIVO  "false" rechaza movimientos que dejen existencia &lt; 0
 *                                   (por omisión se permite, como antes, y se registra un aviso).
 *      AMX_INVENTARIO_BITACORA      "true" registra cada movimiento en la tabla Bitacora.
 */
@Stateless
public class InventarioService {

    private static final Logger LOG = Logger.getLogger(InventarioService.class.getName());

    @PersistenceContext(unitName = "amx-corePU")
    private EntityManager em;

    @jakarta.inject.Inject
    private BitacoraService bitacoraService;

    // ------------------------------------------------------------------ Salidas / reintegros

    /** Descuenta la existencia de los productos activos de una venta. */
    public void descontarPorVenta(Venta venta, Usuario usuario) {
        List<VentaProducto> lst = em.createQuery("SELECT v FROM VentaProducto v "
                + "WHERE v.idVenta = :venta AND v.baja = false", VentaProducto.class)
                .setParameter("venta", venta).getResultList();
        Map<Integer, BigDecimal> m = new TreeMap<>();
        for (VentaProducto vp : lst) {
            acumular(m, vp.getIdAlmacenProducto().getIdAlmacenProducto(), nz(vp.getCantidad()).negate());
        }
        aplicar(m, "VENTA", venta.getIdVenta(), usuario);
    }

    /** Regresa a existencia los productos indicados (cancelación de una venta). */
    public void reintegrarPorVenta(Venta venta, List<VentaProducto> productos, Usuario usuario) {
        Map<Integer, BigDecimal> m = new TreeMap<>();
        for (VentaProducto vp : productos) {
            acumular(m, vp.getIdAlmacenProducto().getIdAlmacenProducto(), nz(vp.getCantidad()));
        }
        aplicar(m, "CANC_VENTA", venta.getIdVenta(), usuario);
    }

    /** Descuenta del almacén de origen lo enviado en una transferencia. */
    public void descontarPorTransferencia(Transferencia transferencia, Usuario usuario) {
        List<TransferenciaDetalle> lst = em.createQuery("SELECT t FROM TransferenciaDetalle t "
                + "WHERE t.idTransferencia = :t AND t.baja = false", TransferenciaDetalle.class)
                .setParameter("t", transferencia).getResultList();
        Map<Integer, BigDecimal> m = new TreeMap<>();
        for (TransferenciaDetalle td : lst) {
            acumular(m, td.getIdAlmacenProducto().getIdAlmacenProducto(), nz(td.getCantidad()).negate());
        }
        aplicar(m, "TRANSFER", transferencia.getIdTransferencia(), usuario);
    }

    /** Descuenta la existencia de un pedido en línea. */
    public void descontarPorPedido(PedidoEnLinea pedido) {
        aplicar(deltasPedido(pedido, true), "PEDIDO", pedido.getIdPedidoEnLinea(), null);
    }

    /** Regresa la existencia de un pedido en línea que ya se había descontado. */
    public void reintegrarPorPedido(PedidoEnLinea pedido) {
        aplicar(deltasPedido(pedido, false), "CANC_PEDIDO", pedido.getIdPedidoEnLinea(), null);
    }

    private Map<Integer, BigDecimal> deltasPedido(PedidoEnLinea pedido, boolean salida) {
        List<PedidoEnLineaDetalle> lst = em.createQuery("SELECT d FROM PedidoEnLineaDetalle d "
                + "WHERE d.idPedidoEnLinea = :p", PedidoEnLineaDetalle.class)
                .setParameter("p", pedido).getResultList();
        Map<Integer, BigDecimal> m = new TreeMap<>();
        for (PedidoEnLineaDetalle d : lst) {
            BigDecimal c = nz(d.getCantidad());
            acumular(m, d.getIdAlmacenProducto().getIdAlmacenProducto(), salida ? c.negate() : c);
        }
        return m;
    }

    // ------------------------------------------------------------------ Traslado entre almacenes

    /**
     * Traslado entre dos almacenes de la MISMA tienda: baja la existencia del almacén origen y la
     * sube en el destino, en la misma transacción. Si el producto/talla no existe en el destino lo
     * crea (copia mínimo, máximo y código de barras del origen). Los renglones son los
     * TransferenciaDetalle activos de la transferencia, que ya deben estar guardados (persist+flush).
     * La existencia del origen nunca puede quedar negativa en un traslado, aunque
     * AMX_PERMITIR_STOCK_NEGATIVO lo permita para ventas.
     */
    public void trasladarEntreAlmacenes(Transferencia transferencia, Almacen origen, Almacen destino,
            Usuario usuario) {
        if (origen == null || destino == null) {
            throw new IllegalArgumentException("Debe indicar el almacén origen y el destino");
        }
        if (origen.getIdAlmacen().equals(destino.getIdAlmacen())) {
            throw new IllegalArgumentException("El almacén origen y el destino deben ser distintos");
        }
        if (origen.getIdTienda() == null || destino.getIdTienda() == null
                || !origen.getIdTienda().getIdTienda().equals(destino.getIdTienda().getIdTienda())) {
            throw new IllegalArgumentException("Los dos almacenes deben pertenecer a la misma tienda");
        }
        List<TransferenciaDetalle> lst = em.createQuery("SELECT t FROM TransferenciaDetalle t "
                + "WHERE t.idTransferencia = :t AND t.baja = false", TransferenciaDetalle.class)
                .setParameter("t", transferencia).getResultList();
        if (lst.isEmpty()) {
            throw new IllegalArgumentException("El traslado no tiene productos");
        }
        Date ahora = new Date();
        Map<Integer, BigDecimal> salidas = new TreeMap<>();
        Map<Integer, BigDecimal> m = new TreeMap<>();
        for (TransferenciaDetalle td : lst) {
            AlmacenProducto ap = td.getIdAlmacenProducto();
            BigDecimal c = nz(td.getCantidad());
            if (c.signum() <= 0) {
                throw new IllegalArgumentException("La cantidad a trasladar debe ser mayor a cero");
            }
            if (!ap.getIdAlmacen().getIdAlmacen().equals(origen.getIdAlmacen())) {
                throw new IllegalArgumentException("El producto " + ap.getIdAlmacenProducto()
                        + " no pertenece al almacén origen");
            }
            AlmacenProducto dest = buscarOCrearDestino(ap, destino, ahora);
            acumular(salidas, ap.getIdAlmacenProducto(), c);
            acumular(m, ap.getIdAlmacenProducto(), c.negate());
            acumular(m, dest.getIdAlmacenProducto(), c);
        }
        em.flush();
        for (Map.Entry<Integer, BigDecimal> e : salidas.entrySet()) {   // TreeMap: orden por id
            AlmacenProducto ap = bloquear(e.getKey());
            if (nz(ap.getExistencia()).compareTo(e.getValue()) < 0) {
                throw new ExistenciaInsuficienteException("Existencia insuficiente (id " + e.getKey()
                        + "): hay " + nz(ap.getExistencia()) + " y se requieren " + e.getValue());
            }
        }
        aplicar(m, "TRASLADO", transferencia.getIdTransferencia(), usuario);
    }

    private AlmacenProducto buscarOCrearDestino(AlmacenProducto origen, Almacen destino, Date ahora) {
        List<AlmacenProducto> r = em.createQuery("SELECT a FROM AlmacenProducto a "
                + "WHERE a.baja = false AND a.idProductoColorTipoMaterial = :pctm "
                + "AND a.idTalla = :talla AND a.idAlmacen = :almacen ORDER BY a.idAlmacenProducto",
                AlmacenProducto.class)
                .setParameter("pctm", origen.getIdProductoColorTipoMaterial())
                .setParameter("talla", origen.getIdTalla())
                .setParameter("almacen", destino)
                .setMaxResults(1).getResultList();
        if (!r.isEmpty()) {
            return r.get(0);
        }
        AlmacenProducto ap = new AlmacenProducto();
        ap.setBaja(Boolean.FALSE);
        ap.setFechaActualizacion(ahora);
        ap.setIdAlmacen(destino);
        ap.setIdProductoColorTipoMaterial(origen.getIdProductoColorTipoMaterial());
        ap.setIdTalla(origen.getIdTalla());
        ap.setCantidadMinima(nz(origen.getCantidadMinima()));
        ap.setCantidadMaxima(nz(origen.getCantidadMaxima()));
        ap.setExistencia(BigDecimal.ZERO);
        ap.setCodigoBarras(vacio(origen.getCodigoBarras()) ? MyUtil.generarCodigoBarras(ap, em)
                : origen.getCodigoBarras().trim());
        em.persist(ap);
        em.flush();                                 // necesita el id para poder bloquearlo
        return ap;
    }

    // ------------------------------------------------------------------ Entradas

    /**
     * Suma a existencia lo recibido en una entrada. Si el producto/talla no existe en el almacén
     * lo crea. NO modifica cantidadMinima/cantidadMaxima de productos que ya existían (antes se
     * reiniciaban a cero en cada entrada, lo que apagaba las alertas de stock).
     */
    public void ingresarPorEntrada(Entrada entrada, List<EntradaProducto> productos, Usuario usuario) {
        Date ahora = new Date();
        Map<Integer, BigDecimal> m = new TreeMap<>();
        for (EntradaProducto ep : productos) {
            AlmacenProducto ap = buscarOCrear(entrada, ep, ahora);
            acumular(m, ap.getIdAlmacenProducto(), nz(ep.getCantidad()));
        }
        aplicar(m, "ENTRADA", entrada.getIdEntrada(), usuario);
    }

    /**
     * Regresa al inventario las piezas de una devolución. Corre en la transacción del llamador
     * (si falla, se revierte junto con el cupón). Crea una Entrada (tipo "D") por cada almacén
     * de origen y suma la existencia. Las piezas marcadas como defecto NO regresan al stock.
     *
     * @return número de piezas que regresaron al inventario
     */
    public BigDecimal ingresarPorDevolucion(Devolucion devolucion, Usuario usuario) {
        List<DevolucionDetalle> detalles = em.createQuery("SELECT d FROM DevolucionDetalle d "
                + "WHERE d.idDevolucion = :dev AND d.baja = false", DevolucionDetalle.class)
                .setParameter("dev", devolucion).getResultList();

        Map<Almacen, List<DevolucionDetalle>> porAlmacen = new LinkedHashMap<>();
        for (DevolucionDetalle dd : detalles) {
            if (Boolean.TRUE.equals(dd.getDefecto()) || dd.getCantidad() == null || dd.getCantidad() <= 0) {
                continue;
            }
            Almacen alm = dd.getIdVentaProducto().getIdAlmacenProducto().getIdAlmacen();
            porAlmacen.computeIfAbsent(alm, k -> new ArrayList<>()).add(dd);
        }
        if (porAlmacen.isEmpty()) {
            return BigDecimal.ZERO;
        }

        TipoEntrada tipo = em.createQuery("SELECT t FROM TipoEntrada t WHERE t.baja = false "
                + "AND t.idEmpresa = :emp AND t.codigo = :codigo", TipoEntrada.class)
                .setParameter("emp", devolucion.getIdEmpresa())
                .setParameter("codigo", "D")
                .setMaxResults(1).getResultList().stream().findFirst()
                .orElseThrow(() -> new IllegalStateException(
                "No existe el tipo de entrada con código 'D' (devolución) para la empresa"));

        Date ahora = new Date();
        Calendar cal = Calendar.getInstance();
        cal.setTime(ahora);
        int anio = cal.get(Calendar.YEAR);
        BigDecimal total = BigDecimal.ZERO;

        for (Map.Entry<Almacen, List<DevolucionDetalle>> e : porAlmacen.entrySet()) {
            Integer max = em.createQuery("SELECT MAX(x.consecutivo) FROM Entrada x WHERE x.baja = false "
                    + "AND x.idEmpresa = :emp AND x.idTipoEntrada = :tipo AND x.anio = :anio", Integer.class)
                    .setParameter("emp", devolucion.getIdEmpresa())
                    .setParameter("tipo", tipo)
                    .setParameter("anio", anio).getSingleResult();

            Entrada entrada = new Entrada();
            entrada.setIdEmpresa(devolucion.getIdEmpresa());
            entrada.setIdAlmacen(e.getKey());
            entrada.setIdTipoEntrada(tipo);
            entrada.setAnio(anio);
            entrada.setConsecutivo(max == null ? 1 : max + 1);
            entrada.setFechaRecepcion(ahora);
            entrada.setFechaMovimiento(ahora);
            entrada.setMontoSubtotal(0d);
            entrada.setMontoTotal(0d);
            entrada.setIncluyeIVA(false);
            entrada.setIncluyeDescuento(false);
            entrada.setACredito(false);
            entrada.setIdUsuario(usuario);
            entrada.setMigrado(true);
            entrada.setBaja(false);
            em.persist(entrada);

            List<EntradaProducto> eps = new ArrayList<>();
            for (DevolucionDetalle dd : e.getValue()) {
                EntradaProducto ep = new EntradaProducto();
                ep.setIdEntrada(entrada);
                ep.setIdProductoColorTipoMaterial(dd.getIdVentaProducto().getIdProductoColorTipoMaterial());
                ep.setIdTalla(dd.getIdVentaProducto().getIdTalla());
                ep.setCantidad(BigDecimal.valueOf(dd.getCantidad()));
                ep.setCostoProducto(0d);
                ep.setBaja(false);
                em.persist(ep);
                eps.add(ep);
                total = total.add(ep.getCantidad());
            }
            em.flush();
            ingresarPorEntrada(entrada, eps, usuario);
        }
        return total;
    }

    private AlmacenProducto buscarOCrear(Entrada entrada, EntradaProducto ep, Date ahora) {
        TypedQuery<AlmacenProducto> q = em.createQuery("SELECT a FROM AlmacenProducto a "
                + "WHERE a.baja = false AND a.idProductoColorTipoMaterial = :pctm "
                + "AND a.idTalla = :talla AND a.idAlmacen = :almacen ORDER BY a.idAlmacenProducto", AlmacenProducto.class);
        q.setParameter("pctm", ep.getIdProductoColorTipoMaterial());
        q.setParameter("talla", ep.getIdTalla());
        q.setParameter("almacen", entrada.getIdAlmacen());
        q.setMaxResults(1);
        List<AlmacenProducto> r = q.getResultList();
        boolean nuevo = r.isEmpty();
        AlmacenProducto ap = nuevo ? new AlmacenProducto() : r.get(0);

        ap.setBaja(Boolean.FALSE);
        ap.setFechaActualizacion(ahora);
        ap.setIdAlmacen(entrada.getIdAlmacen());
        ap.setIdProductoColorTipoMaterial(ep.getIdProductoColorTipoMaterial());
        ap.setIdTalla(ep.getIdTalla());
        if (nuevo) {
            ap.setCantidadMinima(BigDecimal.ZERO);
            ap.setCantidadMaxima(BigDecimal.ZERO);
            ap.setExistencia(BigDecimal.ZERO);
        }

        String codigo = vacio(ep.getCodigoBarras()) ? null : ep.getCodigoBarras().trim();
        if (codigo == null && !vacio(ap.getCodigoBarras())) {
            codigo = ap.getCodigoBarras();          // conserva el código que ya tenía
        }
        if (codigo == null) {
            codigo = MyUtil.generarCodigoBarras(ap, em);
        }
        ap.setCodigoBarras(codigo);

        if (nuevo) {
            em.persist(ap);
            em.flush();                             // necesita el id para poder bloquearlo
        } else {
            em.merge(ap);
        }
        return ap;
    }

    // ------------------------------------------------------------------ Ajustes e inventario físico

    /**
     * Ajuste manual: deja la existencia en "cantidadNueva". La cantidad anterior se toma de la
     * base bajo bloqueo (no de lo que el usuario veía al abrir el diálogo) y queda guardada en
     * AjusteAlmacen junto con el motivo.
     */
    public AjusteAlmacen ajustarA(Integer idAlmacenProducto, BigDecimal cantidadNueva,
            String motivo, Usuario usuario, Date fecha) {
        AlmacenProducto ap = bloquear(idAlmacenProducto);
        BigDecimal anterior = nz(ap.getExistencia());
        BigDecimal nueva = nz(cantidadNueva);
        if (nueva.signum() < 0 && !permitirNegativo()) {
            throw new ExistenciaInsuficienteException("La existencia no puede ser negativa (" + nueva + ")");
        }
        ap.setExistencia(nueva);
        AjusteAlmacen aj = new AjusteAlmacen();
        aj.setIdAlmacenProducto(ap);
        aj.setIdUsuario(usuario);
        aj.setCantidadAnterior(anterior);
        aj.setCantidadNueva(nueva);
        aj.setMotivoAjuste(motivo);
        aj.setFechaMovimieno(fecha != null ? fecha : new Date());
        em.persist(aj);
        bitacora("AJUSTE", aj.getIdAjusteAlmacen(), ap, anterior, nueva, usuario);
        return aj;
    }

    /** Aplica el conteo físico escaneado como nueva existencia. */
    public void aplicarConteoFisico(List<InventarioAlmacenProducto> conteo, Usuario usuario) {
        Map<Integer, BigDecimal> nuevos = new TreeMap<>();
        for (InventarioAlmacenProducto iap : conteo) {
            if (iap.getCantidadEscaneo() != null) {
                nuevos.put(iap.getIdAlmacenProducto().getIdAlmacenProducto(), iap.getCantidadEscaneo());
            }
        }
        for (Map.Entry<Integer, BigDecimal> e : nuevos.entrySet()) {
            AlmacenProducto ap = bloquear(e.getKey());
            BigDecimal anterior = nz(ap.getExistencia());
            ap.setExistencia(e.getValue());
            bitacora("CONTEO_FISICO", null, ap, anterior, e.getValue(), usuario);
        }
    }

    // ------------------------------------------------------------------ Núcleo

    private void aplicar(Map<Integer, BigDecimal> deltas, String tipo, Integer referencia,
            Usuario usuario) {
        em.flush();                                                     // el refresh de bloquear() descartaría cambios sin enviar
        for (Map.Entry<Integer, BigDecimal> e : deltas.entrySet()) {     // TreeMap: orden por id
            BigDecimal delta = e.getValue();
            if (delta.signum() == 0) {
                continue;
            }
            AlmacenProducto ap = bloquear(e.getKey());
            BigDecimal anterior = nz(ap.getExistencia());
            BigDecimal nueva = anterior.add(delta);
            if (nueva.signum() < 0 && delta.signum() < 0) {
                if (!permitirNegativo()) {
                    throw new ExistenciaInsuficienteException("Existencia insuficiente (id " + e.getKey()
                            + "): hay " + anterior + " y se requieren " + delta.negate());
                }
                LOG.log(Level.WARNING, "Existencia negativa en AlmacenProducto {0}: {1} -> {2} ({3} {4})",
                        new Object[]{e.getKey(), anterior, nueva, tipo, referencia});
            }
            ap.setExistencia(nueva);
            bitacora(tipo, referencia, ap, anterior, nueva, usuario);
        }
    }

    /** Lee el renglón desde la base con bloqueo de escritura (refresca aunque ya estuviera cargado). */
    private AlmacenProducto bloquear(Integer id) {
        List<AlmacenProducto> r = em.createQuery("SELECT a FROM AlmacenProducto a "
                + "WHERE a.idAlmacenProducto = :id", AlmacenProducto.class)
                .setParameter("id", id)
                .setLockMode(LockModeType.PESSIMISTIC_WRITE)
                .setHint("eclipselink.refresh", "true")
                .setHint("eclipselink.refresh.cascade", "NoCascading")
                .getResultList();
        if (r.isEmpty()) {
            throw new IllegalStateException("No existe AlmacenProducto " + id);
        }
        return r.get(0);
    }

    private void bitacora(String tipo, Integer referencia, AlmacenProducto ap,
            BigDecimal anterior, BigDecimal nueva, Usuario usuario) {
        if (!"true".equalsIgnoreCase(MyUtil.secreto("AMX_INVENTARIO_BITACORA", false))) {
            return;
        }
        // Misma transacción del movimiento: queda registrado solo si el movimiento se confirma
        bitacoraService.registrarEnTransaccion("INV_" + tipo + (referencia != null ? "#" + referencia : ""),
                "AlmacenProducto", ap.getIdAlmacenProducto(),
                anterior.toPlainString(), nueva.toPlainString(), usuario);
    }

    private static boolean permitirNegativo() {
        return !"false".equalsIgnoreCase(MyUtil.secreto("AMX_PERMITIR_STOCK_NEGATIVO", false));
    }

    private static void acumular(Map<Integer, BigDecimal> m, Integer id, BigDecimal delta) {
        m.merge(id, delta, BigDecimal::add);
    }

    private static BigDecimal nz(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }

    private static boolean vacio(String s) {
        return s == null || s.trim().isEmpty();
    }
}
