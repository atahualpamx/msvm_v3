package com.misistemavendemas.bean;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.ResourceBundle;
import java.util.logging.Level;
import java.util.logging.Logger;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import jakarta.faces.context.ExternalContext;
import jakarta.faces.context.FacesContext;
import jakarta.faces.event.AjaxBehaviorEvent;
import jakarta.inject.Named;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import jakarta.servlet.http.HttpSession;
import jakarta.transaction.UserTransaction;
import com.misistemavendemas.entities.Almacen;
import com.misistemavendemas.entities.AlmacenProducto;
import com.misistemavendemas.entities.Empleado;
import com.misistemavendemas.entities.Empresa;
import com.misistemavendemas.entities.Linea;
import com.misistemavendemas.entities.Marca;
import com.misistemavendemas.entities.Tienda;
import com.misistemavendemas.entities.Transferencia;
import com.misistemavendemas.entities.TransferenciaDetalle;
import com.misistemavendemas.entities.Usuario;
import com.misistemavendemas.task.TaskEntradaTransferencia;
import com.misistemavendemas.services.InventarioService;
import com.misistemavendemas.util.FacesUtil;
import com.misistemavendemas.util.MyUtil;
import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import org.primefaces.PrimeFaces;
import org.primefaces.component.inputnumber.InputNumber;

/**
 *
 * @author AtahualpaMx
 */
@Named("transferenciaBean")
@ViewScoped
public class TransferenciaBean implements Serializable {
    @PersistenceContext(unitName = "amx-corePU") private EntityManager em;
    @Resource private UserTransaction uTx;
    @Inject private InventarioService inventarioService;
    @Inject private ProductoBean productoBean;
    @Inject private EmpleadoBean empleadoBean;
    @Inject private TiendaBean tiendaBean;
    @Inject private AlmacenBean almacenBean;
    @Inject private ConfiguracionBean configuracionBean;
    private static final Logger LOG = Logger.getLogger(TransferenciaBean.class.getCanonicalName());
    private ResourceBundle bundleMessage;
    private ResourceBundle bundleLabel;
    private Query query = null;
    private Empresa empresa;
    private Almacen almacenSeleccionado;
    private Tienda tienda;
    private Usuario usuario;
    private Empleado empleado_recibe;
    private Transferencia transferencia;
    private Marca marca;
    private Linea linea;
    private String modelo;
    private String codigoBarras;
    private int totalSeleccionadosTmp;
    private int totTransferenciasRecibidas;
    private boolean buscar_producto;
    private Date fechaActual;
    private List<Marca> lstMarca;
    private List<Linea> lstLinea;
    private List<AlmacenProducto> lstAlmacenProducto;
    private List<AlmacenProducto> lstProductosSeleccionados;
    private List<AlmacenProducto> lstAlmacenProductoResultadoTrans;
    private List<AlmacenProducto> lstAlmacenProductoResultadoSeleccionados;
    private List<TransferenciaDetalle> lstTransferenciaDetalleTmp;
    private List<Transferencia> lstTransferenciasEnviadas;
    private List<Transferencia> lstTransferenciasRecibidas;
    private List<Tienda> lstTienda;
    private List<Empleado> lstEmpleadoEnvia;
    private List<Empleado> lstEmpleadoRecibe;
    private List<Almacen> lstAlmacen;
    private List<Date> lstRangoRecibido;
    private List<Date> lstRangoEnviado;

    public Date getFechaActual() {
        return fechaActual;
    }

    public void setFechaActual(Date fechaActual) {
        this.fechaActual = fechaActual;
    }

    public List<Date> getLstRangoRecibido() {
        return lstRangoRecibido;
    }

    public void setLstRangoRecibido(List<Date> lstRangoRecibido) {
        this.lstRangoRecibido = lstRangoRecibido;
    }

    public List<Date> getLstRangoEnviado() {
        return lstRangoEnviado;
    }

    public void setLstRangoEnviado(List<Date> lstRangoEnviado) {
        this.lstRangoEnviado = lstRangoEnviado;
    }
    
    public Empleado getEmpleado_recibe() {
        return empleado_recibe;
    }

    public void setEmpleado_recibe(Empleado empleado_recibe) {
        this.empleado_recibe = empleado_recibe;
    }

    public Almacen getAlmacenSeleccionado() {
        return almacenSeleccionado;
    }

    public void setAlmacenSeleccionado(Almacen almacenSeleccionado) {
        this.almacenSeleccionado = almacenSeleccionado;
    }

    public int getTotTransferenciasRecibidas() {
        return totTransferenciasRecibidas;
    }

    public void setTotTransferenciasRecibidas(int totTransferenciasRecibidas) {
        this.totTransferenciasRecibidas = totTransferenciasRecibidas;
    }

    public List<Almacen> getLstAlmacen() {
        return lstAlmacen;
    }

    public void setLstAlmacen(List<Almacen> lstAlmacen) {
        this.lstAlmacen = lstAlmacen;
    }

    public List<Transferencia> getLstTransferenciasEnviadas() {
        return lstTransferenciasEnviadas;
    }

    public void setLstTransferenciasEnviadas(List<Transferencia> lstTransferenciasEnviadas) {
        this.lstTransferenciasEnviadas = lstTransferenciasEnviadas;
    }

    public List<Transferencia> getLstTransferenciasRecibidas() {
        return lstTransferenciasRecibidas;
    }

    public void setLstTransferenciasRecibidas(List<Transferencia> lstTransferenciasRecibidas) {
        this.lstTransferenciasRecibidas = lstTransferenciasRecibidas;
    }    
    
    public List<AlmacenProducto> getLstAlmacenProductoResultadoSeleccionados() {
        return lstAlmacenProductoResultadoSeleccionados;
    }

    public void setLstAlmacenProductoResultadoSeleccionados(List<AlmacenProducto> lstAlmacenProductoResultadoSeleccionados) {
        this.lstAlmacenProductoResultadoSeleccionados = lstAlmacenProductoResultadoSeleccionados;
    }

    public List<AlmacenProducto> getLstAlmacenProductoResultadoTrans() {
        return lstAlmacenProductoResultadoTrans;
    }

    public void setLstAlmacenProductoResultadoTrans(List<AlmacenProducto> lstAlmacenProductoResultadoTrans) {
        this.lstAlmacenProductoResultadoTrans = lstAlmacenProductoResultadoTrans;
    }

    public boolean isBuscar_producto() {
        return buscar_producto;
    }

    public void setBuscar_producto(boolean buscar_producto) {
        this.buscar_producto = buscar_producto;
    }
    
    public List<Tienda> getLstTienda() {
        return lstTienda;
    }

    public void setLstTienda(List<Tienda> lstTienda) {
        this.lstTienda = lstTienda;
    }

    public List<Empleado> getLstEmpleadoEnvia() {
        return lstEmpleadoEnvia;
    }

    public void setLstEmpleadoEnvia(List<Empleado> lstEmpleadoEnvia) {
        this.lstEmpleadoEnvia = lstEmpleadoEnvia;
    }

    public List<Empleado> getLstEmpleadoRecibe() {
        return lstEmpleadoRecibe;
    }

    public void setLstEmpleadoRecibe(List<Empleado> lstEmpleadoRecibe) {
        this.lstEmpleadoRecibe = lstEmpleadoRecibe;
    }

    public String getCodigoBarras() {
        return codigoBarras;
    }

    public void setCodigoBarras(String codigoBarras) {
        this.codigoBarras = codigoBarras;
    }

    public List<TransferenciaDetalle> getLstTransferenciaDetalleTmp() {
        return lstTransferenciaDetalleTmp;
    }

    public void setLstTransferenciaDetalleTmp(List<TransferenciaDetalle> lstTransferenciaDetalleTmp) {
        this.lstTransferenciaDetalleTmp = lstTransferenciaDetalleTmp;
    }

    public int getTotalSeleccionadosTmp() {
        return totalSeleccionadosTmp;
    }

    public void setTotalSeleccionadosTmp(int totalSeleccionadosTmp) {
        this.totalSeleccionadosTmp = totalSeleccionadosTmp;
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

    public List<AlmacenProducto> getLstProductosSeleccionados() {
        return lstProductosSeleccionados;
    }

    public void setLstProductosSeleccionados(List<AlmacenProducto> lstProductosSeleccionados) {
        this.lstProductosSeleccionados = lstProductosSeleccionados;
    }

    public List<Marca> getLstMarca() {
        return lstMarca;
    }

    public void setLstMarca(List<Marca> lstMarca) {
        this.lstMarca = lstMarca;
    }

    public List<Linea> getLstLinea() {
        return lstLinea;
    }

    public void setLstLinea(List<Linea> lstLinea) {
        this.lstLinea = lstLinea;
    }

    public List<AlmacenProducto> getLstAlmacenProducto() {
        return lstAlmacenProducto;
    }

    public void setLstAlmacenProducto(List<AlmacenProducto> lstAlmacenProducto) {
        this.lstAlmacenProducto = lstAlmacenProducto;
    }

    public Transferencia getTransferencia() {
        return transferencia;
    }

    public void setTransferencia(Transferencia transferencia) {
        this.transferencia = transferencia;
    }
    
    @PostConstruct
    public void init(){
        try {
            /* Se carga usuario desde la sesión */
            FacesContext fc = FacesContext.getCurrentInstance();
            ExternalContext ec = fc.getExternalContext();
            ec.getSession(true);
            ec.getFlash().setKeepMessages(true);
            this.bundleMessage = ResourceBundle.getBundle("mensaje", fc.getViewRoot().getLocale());
            this.bundleLabel = ResourceBundle.getBundle("etiqueta", fc.getViewRoot().getLocale());
            HttpSession session = (HttpSession) ec.getSession(false);
            usuario = (Usuario) session.getAttribute("amxUsr");
            if (usuario != null) {
                this.empresa = usuario.getIdEmpresa();
                this.query = this.em.createQuery("SELECT t.idTienda FROM EmpleadoTienda t "
                        + "WHERE t.idEmpleado = :idEmpleado AND t.baja = false", Tienda.class);
                this.query.setParameter("idEmpleado", this.usuario.getIdEmpleado());
                this.tienda = (Tienda) this.query.setMaxResults(1).getSingleResult();
            }
            
            this.fechaActual = MyUtil.convertirToDate(configuracionBean.getConfigurationDateTime());
            Calendar cal = Calendar.getInstance();
            cal.setTime(this.fechaActual);
            cal.add(Calendar.DAY_OF_MONTH, -10);
            this.lstRangoRecibido = new ArrayList<Date>();
            this.lstRangoEnviado = new ArrayList<Date>();
            this.lstRangoRecibido.add(cal.getTime());
            this.lstRangoRecibido.add(fechaActual);
            this.lstRangoEnviado.add(cal.getTime());
            this.lstRangoEnviado.add(fechaActual);
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }
    
    public TransferenciaBean() {
    }
    
    public void nueva_transferencia(){
        try{
            this.transferencia = new Transferencia();
            this.transferencia.setBaja(Boolean.FALSE);
            this.transferencia.setFechaTransferencia(MyUtil.convertirToDate(configuracionBean.getConfigurationDateTime()));
            this.transferencia.setIdTiendaOrigen(this.tienda);
            this.transferencia.setIdUsuario(this.usuario);
            this.transferencia.setObservaciones("");
            this.totalSeleccionadosTmp = 0;
            this.lstTransferenciaDetalleTmp = new ArrayList<>();
            this.lstProductosSeleccionados = new ArrayList<>();
            this.lstAlmacenProductoResultadoTrans = new ArrayList<>();
            cargar_catalogos();
            PrimeFaces.current().executeScript("PF('poptransferencia').show()");
        }catch(Exception ee){
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }
    
    public void cargar_catalogos() {
        this.productoBean.cargar_catalogos();
        this.lstMarca = new ArrayList<>();
        this.lstMarca = this.productoBean.getLstMarca();
        this.lstLinea = new ArrayList<>();
        this.lstLinea = this.productoBean.getLstLinea();
        this.lstAlmacenProducto = null;
        this.lstTienda = tiendaBean.cargarTiendasDiferentes(this.tienda);
        this.lstEmpleadoEnvia = this.empleadoBean.cargarEmpleadosActivos(this.empresa);
    }
    
    public void cargar_producto_almacen() {
        try {
            if (this.marca == null && this.linea == null && (this.modelo == null || this.modelo.equals(""))) {
                FacesUtil.addErrorMessage(null, this.bundleMessage.getString("error_parametro"), "");
            } else {
                PrimeFaces.current().executeScript("PF('wvprod').clearFilters();");
                String strQuery = "SELECT p FROM AlmacenProducto p WHERE p.baja = false AND p.idAlmacen.idTienda.idEmpresa = :idEmpresa "
                        + "AND (:idMarca IS NULL OR p.idProductoColorTipoMaterial.idProducto.idMarca = :idMarca) "
                        + "AND (:idLinea IS NULL OR p.idProductoColorTipoMaterial.idProducto.idLinea = :idLinea) ";
                strQuery += "AND p.idProductoColorTipoMaterial.idProducto.clave LIKE CONCAT('%',:modelo,'%') ";
                
                strQuery += "ORDER BY p.idProductoColorTipoMaterial.idProducto.clave, p.idProductoColorTipoMaterial.idProducto.idMarca.nombre, "
                        + "p.idProductoColorTipoMaterial.idColor.nombre, p.idTalla.mex";
                this.query = this.em.createQuery(strQuery, AlmacenProducto.class);
                this.query.setParameter("idEmpresa", this.empresa);
                this.query.setParameter("idMarca", this.marca);
                this.query.setParameter("idLinea", this.linea);
                this.query.setParameter("modelo", this.modelo == null ? "" : this.modelo);
                this.lstAlmacenProducto = new ArrayList<>();
                this.lstAlmacenProducto = this.query.setMaxResults(100).getResultList();
            }
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }
    
    public void contarCarritoTemporal() {
        this.totalSeleccionadosTmp = 0;
        if (!this.lstTransferenciaDetalleTmp.isEmpty()) {
            for (TransferenciaDetalle v : this.lstTransferenciaDetalleTmp) {
                this.totalSeleccionadosTmp += v.getCantidad().intValue();
            }
        }
    }
    
    public void agregar_seleccionado(AjaxBehaviorEvent event) {
        try {
            if (this.lstTransferenciaDetalleTmp == null) {
                this.lstTransferenciaDetalleTmp = new ArrayList<>();
            }

            InputNumber in = (InputNumber) event.getComponent();
            AlmacenProducto ap = (AlmacenProducto) event.getComponent().getAttributes().get("idAlmacenProducto");

            Object val = in.getValue();
            if (val != null && !val.toString().trim().isEmpty()) {
                BigDecimal cantidad;
                if (val instanceof BigDecimal) {
                    cantidad = (BigDecimal) val;
                } else if (val instanceof Number) {
                    cantidad = BigDecimal.valueOf(((Number) val).doubleValue());
                } else {
                    cantidad = new BigDecimal(val.toString().trim());
                }
                if (cantidad.compareTo(BigDecimal.ZERO) > 0) {
                    agregar_producto_encontrado(ap, cantidad);
                    contarCarritoTemporal();
                }
            }
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, "Error en agregar_seleccionado: " + ee.getMessage(), ee);
        }
    }
    
    public void limpiarTablaProductos(){
        this.lstAlmacenProducto = null;
        PrimeFaces.current().executeScript("PF('wvtrans').clearFilters();");
    }
    
    private void agregar_producto_encontrado(AlmacenProducto ap, BigDecimal cantidad){
        try{
//            int cantidad = 1;
            TransferenciaDetalle vp = new TransferenciaDetalle();
            
            if (this.lstTransferenciaDetalleTmp == null) {
                this.lstTransferenciaDetalleTmp = new ArrayList<>();
            }
            /**
             * Validamos si el arreglo contiene el mismo producto. *
             */
            int cont = 0;
            boolean existeProducto = false;
            for (TransferenciaDetalle transferenciaDetalle : this.lstTransferenciaDetalleTmp) {
                if (ap.getIdAlmacenProducto().equals(transferenciaDetalle.getIdAlmacenProducto().getIdAlmacenProducto())) {
                    existeProducto = true;
                    cantidad = transferenciaDetalle.getCantidad().add(BigDecimal.ONE);
                    break;
                } else {
                    cont++;
                }
            }

            if (existeProducto) {
                vp = this.lstTransferenciaDetalleTmp.get(cont);
                this.lstTransferenciaDetalleTmp.remove(cont);
            } else {
                vp = new TransferenciaDetalle();
            }

            vp.setBaja(false);
            vp.setCantidad(cantidad);
            vp.setIdAlmacenProducto(ap);
            vp.setProductoMigrado(false);
            vp.setIdTransferencia(this.transferencia);
            vp.setRecibido(false);
            this.lstTransferenciaDetalleTmp.add(vp);
            this.codigoBarras = "";

            contarSeleccionados();
        }catch(Exception ee){
            LOG.log(Level.SEVERE, ee.getMessage(), ee);
        }
    }
    
    public void buscar_producto_() {
        try {
            if (!this.codigoBarras.equals("")) {
                this.query = this.em.createQuery("SELECT p FROM AlmacenProducto p WHERE p.baja = false "
                        + "AND p.codigoBarras = :codigoBarras "
                        + "AND p.idAlmacen.idTienda = :idTienda", AlmacenProducto.class);
                this.query.setParameter("idTienda", this.tienda);
                this.query.setParameter("codigoBarras", this.codigoBarras);
                
                if (!this.query.getResultList().isEmpty()) {
                    AlmacenProducto ap = new AlmacenProducto();
                    ap = (AlmacenProducto) this.query.setMaxResults(1).getSingleResult();
                    agregar_producto_encontrado(ap, BigDecimal.ONE);
                } else {
                    this.codigoBarras = "";
                    FacesUtil.addErrorMessage(null, this.bundleMessage.getString("producto_inexistente"), "");
                }
            }
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }
    
    private void contarSeleccionados(){
        this.totalSeleccionadosTmp = 0;
        for(TransferenciaDetalle td : this.lstTransferenciaDetalleTmp){
            this.totalSeleccionadosTmp += td.getCantidad().intValue();
        }
    }
    
    public void buscar_producto_transferencia(){
        this.lstAlmacenProductoResultadoSeleccionados = new ArrayList<>();
        this.lstAlmacenProductoResultadoTrans = new ArrayList<>();
        this.buscar_producto = true;
    }
    
    public void buscar_producto_almacen(){
        try {
            if (this.marca == null && this.linea == null && (this.modelo == null || this.modelo.equals(""))) {
                FacesUtil.addErrorMessage(null, this.bundleMessage.getString("error_parametro"), "");
            } else {
                String strQuery = "SELECT p FROM AlmacenProducto p "
                        + "WHERE p.baja = false "
                        + "AND p.existencia > 0 "
                        + "AND p.idAlmacen.idTienda = :idTienda "
                        + "AND (:idMarca IS NULL OR p.idProductoColorTipoMaterial.idProducto.idMarca = :idMarca) "
                        + "AND (:idLinea IS NULL OR p.idProductoColorTipoMaterial.idProducto.idLinea = :idLinea) "
                        + "AND p.idProductoColorTipoMaterial.idProducto.clave LIKE CONCAT('%',:modelo,'%') "
                        + "ORDER BY p.idProductoColorTipoMaterial.idProducto.clave, "
                        + "p.idProductoColorTipoMaterial.idProducto.idMarca.nombre, "
                        + "p.idProductoColorTipoMaterial.idColor.nombre, p.idTalla.mex";
                this.query = this.em.createQuery(strQuery, AlmacenProducto.class);
                this.query.setParameter("idTienda", this.tienda);
                this.query.setParameter("idMarca", this.marca);
                this.query.setParameter("idLinea", this.linea);
                this.query.setParameter("modelo", this.modelo == null ? "" : this.modelo);
                
                this.lstAlmacenProductoResultadoTrans = new ArrayList<>();
                
                if(this.query.getResultList().isEmpty()){
                    FacesUtil.addErrorMessage(null, this.bundleMessage.getString("sin_registros"), "");
                }else{
                    this.lstAlmacenProductoResultadoTrans = this.query.getResultList();
                    PrimeFaces current = PrimeFaces.current();
                    current.executeScript("PF('popresultado').show();");
                }                
            }
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }
    
    public void agregar_seleccionados(){
        lstAlmacenProductoResultadoTrans = null;
        this.marca = null;
        this.linea = null;
        this.modelo = "";
        PrimeFaces current = PrimeFaces.current();
        current.executeScript("PF('popresultado').hide();");
    }
    
    public void guardar_seleccionados(){
        try{
            if (this.lstTransferenciaDetalleTmp != null) {
                if (!this.lstTransferenciaDetalleTmp.isEmpty()) {
                    uTx.begin();
                    this.em.persist(this.transferencia);
                    
                    for (TransferenciaDetalle td : this.lstTransferenciaDetalleTmp) {
                        td.setIdTransferencia(this.transferencia);
                        this.em.persist(td);
                    }
                    this.em.flush();
                    // Misma transacción: la transferencia y la baja de existencia se guardan juntas o no se guardan
                    this.inventarioService.descontarPorTransferencia(this.transferencia, this.usuario);
                    uTx.commit();
                    
                    FacesUtil.addSuccessMessage(null, this.bundleMessage.getString("transferencia_enviada"),
                            this.bundleMessage.getString("transferencia_enviada"));
                    PrimeFaces current = PrimeFaces.current();
                    String mensaje = String.format(this.bundleMessage.getString("aviso_transferencia") + " " + this.totalSeleccionadosTmp + " "
                            + this.bundleLabel.getString("producto").toLowerCase() + ""
                            + (this.totalSeleccionadosTmp > 1 ? "s" : "") + " " + bundleMessage.getString("tienda_origen") + " " + this.transferencia.getIdTiendaOrigen().getNombre().toUpperCase());
                    current.executeScript("PF('poptransferencia').hide();");
                    current.executeScript("PF('popresultado').hide();");
                    current.executeScript("fnMandarMensaje([{name:'myMessage',value:'" + mensaje + "'},{name:'idTienda',value:'" + this.transferencia.getIdTiendaDestino().getIdTienda() + "'}]);");
                    lstTransferenciaDetalleTmp = null;
                    this.transferencia = null;
                    this.totalSeleccionadosTmp = 0;
                }
            } else {
                FacesUtil.addErrorMessage(null, this.bundleMessage.getString("transferencia_vacia"),
                        this.bundleMessage.getString("transferencia_vacia"));
            }
        }catch(Exception ee){
            com.misistemavendemas.util.TxUtil.rollback(uTx);
            FacesUtil.addErrorMessage(null, this.bundleMessage.getString("transferencia_error"), 
                        this.bundleMessage.getString("transferencia_error"));
            LOG.log(Level.SEVERE, ee.getMessage(), ee);
        }
    }
    
    public void buscar_recibidas(){
        try{
            SimpleDateFormat sdf1 = new SimpleDateFormat("yyyy-MM-dd");
            SimpleDateFormat sdf2 = new SimpleDateFormat("yyyy-MM-dd HH:mm");
            Date fecha1 = sdf2.parse(sdf1.format(this.lstRangoRecibido.get(0)).concat(" ").concat("00:00"));
            Date fecha2 = sdf2.parse(sdf1.format(this.lstRangoRecibido.get(1)).concat(" ").concat("23:59"));
            this.query = this.em.createQuery("SELECT t FROM Transferencia t WHERE t.baja = false AND t.fechaTransferencia BETWEEN :fecha1 AND :fecha2 "
                    + "AND t.idTiendaDestino = :idTienda AND t.idTiendaOrigen <> t.idTiendaDestino ORDER BY t.fechaTransferencia DESC", Transferencia.class);
            this.query.setParameter("idTienda", this.tienda)
                    .setParameter("fecha1", fecha1)
                    .setParameter("fecha2", fecha2);
            this.lstTransferenciasRecibidas = this.query.getResultList();
        }catch(Exception ee){
            LOG.log(Level.SEVERE, ee.getMessage(), ee);
        }
    }
    
    public void borrar_campos(){
        this.empleado_recibe = null;
        this.almacenSeleccionado = null;
        buscar_recibidas();
    }
    
    public void buscar_enviadas(){
        try{
            SimpleDateFormat sdf1 = new SimpleDateFormat("yyyy-MM-dd");
            SimpleDateFormat sdf2 = new SimpleDateFormat("yyyy-MM-dd HH:mm");
            Date fecha1 = sdf2.parse(sdf1.format(this.lstRangoEnviado.get(0)).concat(" ").concat("00:00"));
            Date fecha2 = sdf2.parse(sdf1.format(this.lstRangoEnviado.get(1)).concat(" ").concat("23:59"));
            this.query = this.em.createQuery("SELECT t FROM Transferencia t WHERE t.baja = false AND t.fechaTransferencia BETWEEN :fecha1 AND :fecha2 "
                    + "AND t.idTiendaOrigen = :idTienda AND t.idTiendaOrigen <> t.idTiendaDestino ORDER BY t.fechaTransferencia DESC", Transferencia.class);
            this.query.setParameter("idTienda", this.tienda)
                    .setParameter("fecha1", fecha1)
                    .setParameter("fecha2", fecha2);
            this.lstTransferenciasEnviadas = new ArrayList<>();
            this.lstTransferenciasEnviadas = this.query.getResultList();
        }catch(Exception ee){
            LOG.log(Level.SEVERE, ee.getMessage(), ee);
        }
    }
    
    public void ver_transferencia(Transferencia trans){
        try{
            PrimeFaces current = PrimeFaces.current();
            this.transferencia = trans;
            this.query = this.em.createQuery("SELECT t FROM TransferenciaDetalle t WHERE t.baja = false "
                    + "AND t.idTransferencia = :idTransferencia", TransferenciaDetalle.class);
            this.query.setParameter("idTransferencia", trans);
            this.lstTransferenciaDetalleTmp = new ArrayList<>();
            this.lstTransferenciaDetalleTmp = this.query.getResultList();
            cargar_almacen();
            this.lstEmpleadoRecibe = this.empleadoBean.cargarEmpleadosActivos(this.empresa);
            current.executeScript("PF('poptransferenciarecibida').show();");
        }catch(Exception ee){
            LOG.log(Level.SEVERE, ee.getMessage(), ee);
        }
    }
    
    public void verificar_transferencias_recibidas(){
        try{
            this.query = this.em.createQuery("SELECT t FROM Transferencia t WHERE t.baja = false "
                    + "AND t.idTiendaDestino = :idTienda AND t.fechaRecepcion IS NULL ", Transferencia.class);
            this.query.setParameter("idTienda", this.tienda);
            this.totTransferenciasRecibidas = this.query.getResultList().size();
        }catch(Exception ee){
            LOG.log(Level.SEVERE, ee.getMessage(), ee);
        }
    }
    
    public void cargar_almacen(){
        this.lstAlmacen = new ArrayList<>();
        this.lstAlmacen = this.almacenBean.cargarAlmaceness(this.tienda);
    }
    
    public void enviar_producto_almacen(TransferenciaDetalle td){
        try{
            if (Boolean.TRUE.equals(td.getProductoMigrado())) {
                FacesUtil.addErrorMessage(null, "Este producto ya fue enviado al almacén", "");
                return;
            }
            uTx.begin();
            this.transferencia.setFechaRecepcion(MyUtil.convertirToDate(configuracionBean.getConfigurationDateTime()));
            //this.transferencia.setIdEmpleadoRecibe(this.empleado_recibe);
            this.em.merge(this.transferencia);
                        
            /** Se marca como migrada la transferencia **/
            td.setRecibido(true);
            td.setProductoMigrado(true);
            td.setIdAlmacenDestino(almacenSeleccionado);
            this.em.merge(td);
            
            this.em.flush();
            uTx.commit();
            
            new TaskEntradaTransferencia(em, uTx, usuario, transferencia, almacenSeleccionado, td, inventarioService);
            ver_transferencia(td.getIdTransferencia());
            FacesUtil.addSuccessMessage(null, this.bundleMessage.getString("almacen_actualizado"), "");
            
        }catch(Exception ee){
            com.misistemavendemas.util.TxUtil.rollback(uTx);
            LOG.log(Level.SEVERE, ee.getMessage(), ee);
        }
    }
}
