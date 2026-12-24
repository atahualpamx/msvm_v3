package com.misistemavendemas.bean;

import com.misistemavendemas.entities.Almacen;
import com.misistemavendemas.entities.AlmacenProducto;
import com.misistemavendemas.entities.Linea;
import com.misistemavendemas.entities.Marca;
import com.misistemavendemas.entities.Menu;
import com.misistemavendemas.entities.Tienda;
import com.misistemavendemas.entities.Transferencia;
import com.misistemavendemas.entities.TransferenciaDetalle;
import com.misistemavendemas.entities.Usuario;
import com.misistemavendemas.services.ExistenciaInsuficienteException;
import com.misistemavendemas.services.InventarioService;
import com.misistemavendemas.util.FacesUtil;
import com.misistemavendemas.util.MyUtil;
import com.misistemavendemas.util.TxUtil;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import jakarta.faces.context.ExternalContext;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.servlet.http.HttpSession;
import jakarta.transaction.UserTransaction;
import java.io.Serializable;
import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.ResourceBundle;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.primefaces.PrimeFaces;

/**
 * Traslado de productos entre almacenes de la MISMA tienda. Se aplica al instante: baja la existencia
 * del almacén origen y la sube en el destino (InventarioService.trasladarEntreAlmacenes). El historial
 * se guarda en Transferencia/TransferenciaDetalle con tienda origen = tienda destino, recibida en el
 * acto, de modo que no aparece como pendiente en la pantalla de transferencias entre tiendas.
 */
@Named("trasladoAlmacenBean")
@ViewScoped
public class TrasladoAlmacenBean implements Serializable {

    private static final long serialVersionUID = 1L;
    private static final Logger LOG = Logger.getLogger(TrasladoAlmacenBean.class.getCanonicalName());
    private static final int MAX_OBSERVACIONES = 200;
    private static final int MAX_RESULTADOS = 200;

    /** Renglón del resultado de búsqueda: producto del almacén origen y cantidad capturada. */
    public static class Renglon implements Serializable {

        private static final long serialVersionUID = 1L;
        private AlmacenProducto almacenProducto;
        private BigDecimal cantidad;

        public Renglon(AlmacenProducto almacenProducto) {
            this.almacenProducto = almacenProducto;
        }

        public AlmacenProducto getAlmacenProducto() {
            return almacenProducto;
        }

        public BigDecimal getCantidad() {
            return cantidad;
        }

        public void setCantidad(BigDecimal cantidad) {
            this.cantidad = cantidad;
        }
    }

    @PersistenceContext(unitName = "amx-corePU")
    private EntityManager em;
    @Resource
    private UserTransaction uTx;
    @Inject
    private InventarioService inventarioService;
    @Inject
    private ProductoBean productoBean;
    @Inject
    private AlmacenBean almacenBean;
    @Inject
    private ConfiguracionBean configuracionBean;

    private ResourceBundle bundleMessage;
    private Usuario usuario;
    private boolean autorizado;
    private Tienda tienda;
    private Almacen almacenOrigen;
    private Almacen almacenDestino;
    private Marca marca;
    private Linea linea;
    private String modelo;
    private String observaciones;
    private Date fechaActual;
    private List<Almacen> lstAlmacen = new ArrayList<>();
    private List<Marca> lstMarca = new ArrayList<>();
    private List<Linea> lstLinea = new ArrayList<>();
    private List<Renglon> lstResultado = new ArrayList<>();
    private List<TransferenciaDetalle> lstCarrito = new ArrayList<>();
    private List<Date> lstRango = new ArrayList<>();
    private List<Transferencia> lstHistorial = new ArrayList<>();
    private Transferencia trasladoVisto;
    private List<TransferenciaDetalle> lstDetalleVisto = new ArrayList<>();

    @PostConstruct
    public void init() {
        try {
            FacesContext fc = FacesContext.getCurrentInstance();
            ExternalContext ec = fc.getExternalContext();
            this.bundleMessage = ResourceBundle.getBundle("mensaje", fc.getViewRoot().getLocale());
            HttpSession session = (HttpSession) ec.getSession(false);
            this.usuario = session == null ? null : (Usuario) session.getAttribute("amxUsr");
            this.autorizado = session != null && this.usuario != null && tienePermiso(session);
            if (this.autorizado) {
                this.tienda = this.em.createQuery("SELECT t.idTienda FROM EmpleadoTienda t "
                        + "WHERE t.idEmpleado = :idEmpleado AND t.baja = false", Tienda.class)
                        .setParameter("idEmpleado", this.usuario.getIdEmpleado())
                        .setMaxResults(1).getSingleResult();
                this.lstAlmacen = this.almacenBean.cargarAlmaceness(this.tienda);
                this.productoBean.cargar_catalogos();
                this.lstMarca = this.productoBean.getLstMarca();
                this.lstLinea = this.productoBean.getLstLinea();
            }
            this.fechaActual = MyUtil.convertirToDate(this.configuracionBean.getConfigurationDateTime());
            Calendar cal = Calendar.getInstance();
            cal.setTime(this.fechaActual);
            cal.add(Calendar.DAY_OF_MONTH, -10);
            this.lstRango = new ArrayList<>();
            this.lstRango.add(cal.getTime());
            this.lstRango.add(this.fechaActual);
            buscarHistorial();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage(), ee);
        }
    }

    /** Mismo permiso que la pantalla de transferencias (opción TRANSFERENCIA del menú del usuario). */
    @SuppressWarnings("unchecked")
    private static boolean tienePermiso(HttpSession session) {
        Object o = session.getAttribute("listMenu");
        if (!(o instanceof List)) {
            return false;
        }
        for (Object m : (List<Object>) o) {
            if (m instanceof Menu && "TRANSFERENCIA".equals(((Menu) m).getUrl())) {
                return true;
            }
        }
        return false;
    }

    public boolean isAutorizado() {
        return autorizado;
    }

    // ------------------------------------------------------------------ Selección de almacenes

    /** Almacenes que se pueden elegir como destino: todos los de la tienda menos el origen. */
    public List<Almacen> getLstAlmacenDestino() {
        List<Almacen> r = new ArrayList<>();
        for (Almacen a : this.lstAlmacen) {
            if (this.almacenOrigen == null || !a.getIdAlmacen().equals(this.almacenOrigen.getIdAlmacen())) {
                r.add(a);
            }
        }
        return r;
    }

    public boolean isSinAlmacenesSuficientes() {
        return this.autorizado && (this.lstAlmacen == null || this.lstAlmacen.size() < 2);
    }

    /** Al cambiar el origen el carrito y los resultados dejan de aplicar. */
    public void cambiarOrigen() {
        this.lstCarrito = new ArrayList<>();
        this.lstResultado = new ArrayList<>();
        if (this.almacenOrigen != null && this.almacenDestino != null
                && this.almacenOrigen.getIdAlmacen().equals(this.almacenDestino.getIdAlmacen())) {
            this.almacenDestino = null;
        }
    }

    // ------------------------------------------------------------------ Búsqueda y carrito

    public void buscar() {
        if (!this.autorizado) {
            return;
        }
        try {
            if (this.almacenOrigen == null || !perteneceATienda(this.almacenOrigen)) {
                FacesUtil.addErrorMessage(null, this.bundleMessage.getString("traslado_sin_almacenes"), "");
                return;
            }
            if (this.marca == null && this.linea == null && (this.modelo == null || this.modelo.trim().isEmpty())) {
                FacesUtil.addErrorMessage(null, this.bundleMessage.getString("error_parametro"), "");
                return;
            }
            List<AlmacenProducto> r = this.em.createQuery("SELECT p FROM AlmacenProducto p "
                    + "WHERE p.baja = false AND p.existencia > 0 AND p.idAlmacen = :almacen "
                    + "AND (:idMarca IS NULL OR p.idProductoColorTipoMaterial.idProducto.idMarca = :idMarca) "
                    + "AND (:idLinea IS NULL OR p.idProductoColorTipoMaterial.idProducto.idLinea = :idLinea) "
                    + "AND p.idProductoColorTipoMaterial.idProducto.clave LIKE CONCAT('%',:modelo,'%') "
                    + "ORDER BY p.idProductoColorTipoMaterial.idProducto.clave, "
                    + "p.idProductoColorTipoMaterial.idProducto.idMarca.nombre, "
                    + "p.idProductoColorTipoMaterial.idColor.nombre, p.idTalla.mex", AlmacenProducto.class)
                    .setParameter("almacen", this.almacenOrigen)
                    .setParameter("idMarca", this.marca)
                    .setParameter("idLinea", this.linea)
                    .setParameter("modelo", this.modelo == null ? "" : this.modelo.trim())
                    .setMaxResults(MAX_RESULTADOS).getResultList();
            this.lstResultado = new ArrayList<>();
            for (AlmacenProducto ap : r) {
                this.lstResultado.add(new Renglon(ap));
            }
            if (this.lstResultado.isEmpty()) {
                FacesUtil.addErrorMessage(null, this.bundleMessage.getString("sin_registros"), "");
            }
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage(), ee);
        }
    }

    public void agregar(Renglon r) {
        if (!this.autorizado) {
            return;
        }
        try {
            BigDecimal c = r.getCantidad();
            if (c == null || c.signum() <= 0) {
                FacesUtil.addErrorMessage(null, this.bundleMessage.getString("traslado_cantidad_invalida"), "");
                return;
            }
            AlmacenProducto ap = r.getAlmacenProducto();
            TransferenciaDetalle existente = buscarEnCarrito(ap);
            BigDecimal yaEnCarrito = existente == null ? BigDecimal.ZERO : existente.getCantidad();
            BigDecimal existencia = ap.getExistencia() == null ? BigDecimal.ZERO : ap.getExistencia();
            if (yaEnCarrito.add(c).compareTo(existencia) > 0) {
                FacesUtil.addErrorMessage(null, this.bundleMessage.getString("traslado_existencia_insuficiente"), "");
                return;
            }
            if (existente != null) {
                existente.setCantidad(yaEnCarrito.add(c));
            } else {
                TransferenciaDetalle td = new TransferenciaDetalle();
                td.setIdAlmacenProducto(ap);
                td.setCantidad(c);
                td.setBaja(false);
                this.lstCarrito.add(td);
            }
            r.setCantidad(null);
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage(), ee);
        }
    }

    public void quitar(TransferenciaDetalle td) {
        this.lstCarrito.remove(td);
    }

    private TransferenciaDetalle buscarEnCarrito(AlmacenProducto ap) {
        for (TransferenciaDetalle td : this.lstCarrito) {
            if (td.getIdAlmacenProducto().getIdAlmacenProducto().equals(ap.getIdAlmacenProducto())) {
                return td;
            }
        }
        return null;
    }

    public BigDecimal getTotalPiezas() {
        BigDecimal t = BigDecimal.ZERO;
        for (TransferenciaDetalle td : this.lstCarrito) {
            t = t.add(td.getCantidad());
        }
        return t;
    }

    // ------------------------------------------------------------------ Guardar

    public void guardar() {
        if (!this.autorizado) {
            return;
        }
        if (this.lstCarrito.isEmpty()) {
            FacesUtil.addErrorMessage(null, this.bundleMessage.getString("traslado_sin_productos"), "");
            return;
        }
        if (this.almacenOrigen == null || this.almacenDestino == null
                || !perteneceATienda(this.almacenOrigen) || !perteneceATienda(this.almacenDestino)) {
            FacesUtil.addErrorMessage(null, this.bundleMessage.getString("traslado_sin_almacenes"), "");
            return;
        }
        if (this.almacenOrigen.getIdAlmacen().equals(this.almacenDestino.getIdAlmacen())) {
            FacesUtil.addErrorMessage(null, this.bundleMessage.getString("traslado_mismo_almacen"), "");
            return;
        }
        try {
            Date ahora = MyUtil.convertirToDate(this.configuracionBean.getConfigurationDateTime());
            uTx.begin();
            Transferencia t = new Transferencia();
            t.setBaja(Boolean.FALSE);
            t.setFechaTransferencia(ahora);
            t.setFechaRecepcion(ahora);                      // se recibe en el acto
            t.setIdTiendaOrigen(this.tienda);
            t.setIdTiendaDestino(this.tienda);
            t.setIdEmpleadoEnvia(this.usuario.getIdEmpleado());
            t.setIdEmpleadoRecibe(this.usuario.getIdEmpleado());
            t.setIdUsuario(this.usuario);
            t.setObservaciones(armarObservaciones());
            this.em.persist(t);
            for (TransferenciaDetalle td : this.lstCarrito) {
                td.setIdTransferencia(t);
                td.setIdAlmacenDestino(this.almacenDestino);
                td.setRecibido(Boolean.TRUE);
                td.setProductoMigrado(Boolean.TRUE);
                td.setBaja(false);
                this.em.persist(td);
            }
            this.em.flush();
            // Misma transacción: el historial y el movimiento de existencia se guardan juntos o no se guardan
            this.inventarioService.trasladarEntreAlmacenes(t, this.almacenOrigen, this.almacenDestino, this.usuario);
            uTx.commit();

            FacesUtil.addSuccessMessage(null, this.bundleMessage.getString("traslado_guardado"), "");
            this.lstCarrito = new ArrayList<>();
            this.lstResultado = new ArrayList<>();
            this.observaciones = null;
            buscarHistorial();
        } catch (Exception ee) {
            TxUtil.rollback(uTx);
            this.lstCarrito = recrearCarrito();
            if (causadoPorExistencia(ee)) {
                FacesUtil.addErrorMessage(null, this.bundleMessage.getString("traslado_existencia_insuficiente"), "");
            } else {
                FacesUtil.addErrorMessage(null, this.bundleMessage.getString("traslado_error"), "");
            }
            LOG.log(Level.SEVERE, ee.getMessage(), ee);
        }
    }

    /**
     * Tras un rollback los renglones ya fueron marcados como persistidos (id asignado): se copian a
     * renglones nuevos para que el usuario pueda corregir y volver a guardar.
     */
    private List<TransferenciaDetalle> recrearCarrito() {
        List<TransferenciaDetalle> nuevo = new ArrayList<>();
        for (TransferenciaDetalle td : this.lstCarrito) {
            TransferenciaDetalle c = new TransferenciaDetalle();
            c.setIdAlmacenProducto(td.getIdAlmacenProducto());
            c.setCantidad(td.getCantidad());
            c.setBaja(false);
            nuevo.add(c);
        }
        return nuevo;
    }

    private String armarObservaciones() {
        String s = "TRASLADO ENTRE ALMACENES: " + this.almacenOrigen.getNombre() + " -> " + this.almacenDestino.getNombre();
        if (this.observaciones != null && !this.observaciones.trim().isEmpty()) {
            s += ". " + this.observaciones.trim();
        }
        return s.length() > MAX_OBSERVACIONES ? s.substring(0, MAX_OBSERVACIONES) : s;
    }

    private static boolean causadoPorExistencia(Throwable t) {
        while (t != null) {
            if (t instanceof ExistenciaInsuficienteException) {
                return true;
            }
            t = t.getCause();
        }
        return false;
    }

    /** El almacén debe ser uno de los de la tienda del usuario (no se confía en lo que llegue del navegador). */
    private boolean perteneceATienda(Almacen a) {
        if (a == null || a.getIdAlmacen() == null) {
            return false;
        }
        for (Almacen x : this.lstAlmacen) {
            if (x.getIdAlmacen().equals(a.getIdAlmacen())) {
                return true;
            }
        }
        return false;
    }

    // ------------------------------------------------------------------ Historial

    public void buscarHistorial() {
        try {
            if (this.tienda == null || this.lstRango == null || this.lstRango.size() < 2
                    || this.lstRango.get(0) == null || this.lstRango.get(1) == null) {
                this.lstHistorial = new ArrayList<>();
                return;
            }
            SimpleDateFormat sdf1 = new SimpleDateFormat("yyyy-MM-dd");
            SimpleDateFormat sdf2 = new SimpleDateFormat("yyyy-MM-dd HH:mm");
            Date f1 = sdf2.parse(sdf1.format(this.lstRango.get(0)) + " 00:00");
            Date f2 = sdf2.parse(sdf1.format(this.lstRango.get(1)) + " 23:59");
            this.lstHistorial = this.em.createQuery("SELECT t FROM Transferencia t WHERE t.baja = false "
                    + "AND t.idTiendaOrigen = :tienda AND t.idTiendaDestino = :tienda "
                    + "AND t.fechaTransferencia BETWEEN :f1 AND :f2 ORDER BY t.fechaTransferencia DESC", Transferencia.class)
                    .setParameter("tienda", this.tienda)
                    .setParameter("f1", f1).setParameter("f2", f2).getResultList();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage(), ee);
        }
    }

    public void verDetalle(Transferencia t) {
        try {
            this.trasladoVisto = t;
            this.lstDetalleVisto = this.em.createQuery("SELECT d FROM TransferenciaDetalle d "
                    + "WHERE d.idTransferencia = :t AND d.baja = false", TransferenciaDetalle.class)
                    .setParameter("t", t).getResultList();
            PrimeFaces.current().executeScript("PF('wvDetalleTraslado').show();");
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage(), ee);
        }
    }

    // ------------------------------------------------------------------ Getters / setters

    public Almacen getAlmacenOrigen() {
        return almacenOrigen;
    }

    public void setAlmacenOrigen(Almacen almacenOrigen) {
        this.almacenOrigen = almacenOrigen;
    }

    public Almacen getAlmacenDestino() {
        return almacenDestino;
    }

    public void setAlmacenDestino(Almacen almacenDestino) {
        this.almacenDestino = almacenDestino;
    }

    public Marca getMarca() {
        return marca;
    }

    public void setMarca(Marca marca) {
        this.marca = marca;
    }

    public Linea getLinea() {
        return linea;
    }

    public void setLinea(Linea linea) {
        this.linea = linea;
    }

    public String getModelo() {
        return modelo;
    }

    public void setModelo(String modelo) {
        this.modelo = modelo;
    }

    public String getObservaciones() {
        return observaciones;
    }

    public void setObservaciones(String observaciones) {
        this.observaciones = observaciones;
    }

    public Date getFechaActual() {
        return fechaActual;
    }

    public List<Almacen> getLstAlmacen() {
        return lstAlmacen;
    }

    public List<Marca> getLstMarca() {
        return lstMarca;
    }

    public List<Linea> getLstLinea() {
        return lstLinea;
    }

    public List<Renglon> getLstResultado() {
        return lstResultado;
    }

    public List<TransferenciaDetalle> getLstCarrito() {
        return lstCarrito;
    }

    public List<Date> getLstRango() {
        return lstRango;
    }

    public void setLstRango(List<Date> lstRango) {
        this.lstRango = lstRango;
    }

    public List<Transferencia> getLstHistorial() {
        return lstHistorial;
    }

    public Transferencia getTrasladoVisto() {
        return trasladoVisto;
    }

    public List<TransferenciaDetalle> getLstDetalleVisto() {
        return lstDetalleVisto;
    }
}
