/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package com.misistemavendemas.bean;

import com.misistemavendemas.clases.AmxPrintConf;
import com.misistemavendemas.entities.Caja;
import com.misistemavendemas.entities.EmpleadoTienda;
import com.misistemavendemas.entities.Empresa;
import com.misistemavendemas.entities.Gasto;
import com.misistemavendemas.entities.Tienda;
import com.misistemavendemas.entities.TipoCaja;
import com.misistemavendemas.entities.TipoGasto;
import com.misistemavendemas.entities.Usuario;
import com.misistemavendemas.util.FacesUtil;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.ResourceBundle;
import java.util.logging.Level;
import java.util.logging.Logger;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import jakarta.inject.Named;
import jakarta.faces.view.ViewScoped;
import jakarta.faces.context.ExternalContext;
import jakarta.faces.context.FacesContext;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import jakarta.servlet.http.HttpSession;
import jakarta.transaction.UserTransaction;
import com.misistemavendemas.entities.CajaMovimiento;
import com.misistemavendemas.entities.TiendaDispositivo;
import com.misistemavendemas.entities.TipoMovimiento;
import com.misistemavendemas.util.MyUtil;
import org.primefaces.PrimeFaces;

/**
 *
 * @author AtahualpaMx
 */
@ViewScoped
@Named("gastoBean")
public class GastoBean implements Serializable {

    private static final Logger LOG = Logger.getLogger(GastoBean.class.getCanonicalName());
    @jakarta.inject.Inject
    private com.misistemavendemas.services.BitacoraService bitacoraService;
    @PersistenceContext(unitName = "amx-corePU")
    private EntityManager em;
    @Resource
    private UserTransaction uTx;
    ResourceBundle bundle;
    @Inject
    private EmpleadoTiendaBean empleadoTiendaBean;
    @Inject
    private ImpresionBean impresionBean;
    @Inject private ConfiguracionBean configuracionBean;

    private Query query;
    private Gasto gasto;
    private Empresa empresa;
    private Usuario usuario;
    private TipoCaja tipoCaja;
    private Tienda tienda;
    private TipoGasto tipoGasto;
    private TiendaDispositivo tiendaDispositivo;
    private String tmpFileToPrint;
    private List<TipoGasto> lstTipoGasto;
    private List<TipoCaja> lstTipoCaja;
    private List<Caja> lstCajas;
    private List<EmpleadoTienda> lstEmpleadoTienda;

    public List<TipoCaja> getLstTipoCaja() {
        return lstTipoCaja;
    }

    public void setLstTipoCaja(List<TipoCaja> lstTipoCaja) {
        this.lstTipoCaja = lstTipoCaja;
    }

    public TipoGasto getTipoGasto() {
        return tipoGasto;
    }

    public void setTipoGasto(TipoGasto tipoGasto) {
        this.tipoGasto = tipoGasto;
    }

    public TipoCaja getTipoCaja() {
        return tipoCaja;
    }

    public void setTipoCaja(TipoCaja tipoCaja) {
        this.tipoCaja = tipoCaja;
    }

    public List<Caja> getLstCajas() {
        return lstCajas;
    }

    public void setLstCajas(List<Caja> lstCajas) {
        this.lstCajas = lstCajas;
    }

    public List<EmpleadoTienda> getLstEmpleadoTienda() {
        return lstEmpleadoTienda;
    }

    public void setLstEmpleadoTienda(List<EmpleadoTienda> lstEmpleadoTienda) {
        this.lstEmpleadoTienda = lstEmpleadoTienda;
    }

    public Gasto getGasto() {
        return gasto;
    }

    public void setGasto(Gasto gasto) {
        this.gasto = gasto;
    }

    public List<TipoGasto> getLstTipoGasto() {
        return lstTipoGasto;
    }

    public void setLstTipoGasto(List<TipoGasto> lstTipoGasto) {
        this.lstTipoGasto = lstTipoGasto;
    }

    @PostConstruct
    void init() {
        try {
            /* Se carga usuario desde la sesión */
            FacesContext fc = FacesContext.getCurrentInstance();
            ExternalContext ec = fc.getExternalContext();
            ec.getSession(true);
            ec.getFlash().setKeepMessages(true);
            this.bundle = ResourceBundle.getBundle("mensaje", fc.getViewRoot().getLocale());
            HttpSession session = (HttpSession) ec.getSession(false);
            this.usuario = (Usuario) session.getAttribute("amxUsr");
            if (usuario != null) {
                this.empresa = usuario.getIdEmpresa();
                this.query = this.em.createQuery("SELECT t.idTienda FROM EmpleadoTienda t "
                        + "WHERE t.idEmpleado = :idEmpleado AND t.baja = false", Tienda.class);
                this.query.setParameter("idEmpleado", this.usuario.getIdEmpleado());
                this.tienda = (Tienda) this.query.setMaxResults(1).getSingleResult();
                cargar_dispositivos();
            }
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public GastoBean() {
    }

    private void cargar_catalogos() {
        try {
            this.query = this.em.createQuery("SELECT t FROM TipoGasto t WHERE t.baja = false "
                    + "ORDER BY t.descripcion", TipoGasto.class);
            this.lstTipoGasto = new ArrayList<>();
            this.lstTipoGasto = this.query.getResultList();

            this.query = this.em.createQuery("SELECT t FROM TipoCaja t WHERE t.baja = false "
                    + "ORDER BY t.nombre", TipoCaja.class);
            this.lstTipoCaja = new ArrayList<>();
            this.lstTipoCaja = this.query.getResultList();

            this.query = this.em.createQuery("SELECT t.idTienda FROM EmpleadoTienda t "
                    + "WHERE t.idEmpleado = :idEmpleado AND t.baja = false", EmpleadoTienda.class);
            this.query.setParameter("idEmpleado", this.usuario.getIdEmpleado());
            this.tienda = (Tienda) this.query.setMaxResults(1).getSingleResult();
            this.lstEmpleadoTienda = new ArrayList<>();
            this.lstEmpleadoTienda = this.empleadoTiendaBean.cargar_empleados_por_tienda(tienda);

        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void cambio_tipo_caja() {
        try {
            this.query = this.em.createQuery("SELECT c FROM Caja c WHERE c.baja = false "
                    + "AND c.idTipoCaja = :tipoCaja AND c.idTienda = :tienda "
                    + "ORDER BY c.numeroCaja", Caja.class);
            this.query.setParameter("tipoCaja", this.tipoCaja);
            this.query.setParameter("tienda", this.tienda);
            this.lstCajas = new ArrayList<>();
            this.lstCajas = this.query.getResultList();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void nuevo_gasto() {
        try {
            PrimeFaces current = PrimeFaces.current();
            cargar_catalogos();
            this.gasto = new Gasto();
            this.tipoCaja = null;
            this.gasto.setIdEmpresa(this.empresa);
            this.gasto.setIdUsuario(this.usuario);
            this.gasto.setFechaMovimiento(MyUtil.convertirToDate(configuracionBean.getConfigurationDateTime()));
            current.executeScript("PF('popgasto').show();");
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void guardar_gasto() {
        try {
            PrimeFaces current = PrimeFaces.current();
            uTx.begin();
            this.em.persist(this.gasto);
//            this.em.flush();
//            uTx.commit();
            FacesUtil.addSuccessMessage(null, this.bundle.getString("registro_satisfactorio"), "");
            current.executeScript("PF('popgasto').hide();");

            /**
             * Se resta el monto de caja *
             */
            Caja caja = new Caja();
            caja = this.gasto.getIdCaja();
            double saldoAnterior = caja.getSaldo();
            double saldoNuevo = (caja.getSaldo() - gasto.getMonto());
            caja.setSaldo(saldoNuevo);
            caja.setFechaModificacion(MyUtil.convertirToDate(configuracionBean.getConfigurationDateTime()));
            caja.setIdUsuario(this.usuario);
//            uTx.begin();
            this.em.merge(caja);
//            this.em.flush();
//            uTx.commit();

            /**
             * Se registra el movimiento de caja, es este caso, siempre será 3
             * (Salida) *
             */
            this.query = em.createNamedQuery("TipoMovimiento.findByIdTipoMovimiento", TipoMovimiento.class);
            this.query.setParameter("idTipoMovimiento", 3);
            TipoMovimiento tm = new TipoMovimiento();
            tm = (TipoMovimiento) this.query.getSingleResult();

            CajaMovimiento cm = new CajaMovimiento();
            cm.setFechaMovimiento(MyUtil.convertirToDate(configuracionBean.getConfigurationDateTime()));
            cm.setIdUsuario(this.usuario);
            cm.setIdTipoMovimiento(tm);
            cm.setSaldoAnterior(saldoAnterior);
            cm.setSaldoNuevo(saldoNuevo);
            cm.setIdCaja(caja);
//            uTx.begin();
            em.persist(cm);
            em.flush();
            uTx.commit();
            this.bitacoraService.registrar("GASTO", "Gasto", this.gasto.getIdGasto(), "saldoCaja=" + saldoAnterior,
                    "monto=" + this.gasto.getMonto() + "; saldoCaja=" + saldoNuevo);
            
            generarTicketVentaServer(this.gasto);
            List<AmxPrintConf> lst = new ArrayList<>();
            AmxPrintConf impr = new AmxPrintConf();
            impr.setComputerId(this.tiendaDispositivo.getComputadoraId());
            impr.setPrinterId(this.tiendaDispositivo.getImpresoraTicketId());
            impr.setFileToPrint(this.tmpFileToPrint);
            lst.add(impr);
            this.impresionBean.setImpresion(lst);
            this.impresionBean.enviar_impresion();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void nuevo_tipo_gasto() {
        try {
            PrimeFaces current = PrimeFaces.current();
            this.tipoGasto = new TipoGasto();
            this.tipoGasto.setBaja(false);
            this.tipoGasto.setIdEmpresa(this.empresa);
            current.executeScript("PF('poptipogasto').show();");
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void guardar_tipo_gasto() {
        try {
            PrimeFaces current = PrimeFaces.current();
            uTx.begin();
            this.em.persist(this.tipoGasto);
            this.em.flush();
            uTx.commit();
            FacesUtil.addSuccessMessage(null, this.bundle.getString("registro_satisfactorio"), "");
            current.executeScript("PF('poptipogasto').hide();");
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void tipo_gasto_close() {
        try {
            this.query = this.em.createQuery("SELECT t FROM TipoGasto t WHERE t.baja = false "
                    + "ORDER BY t.descripcion", TipoGasto.class);
            this.lstTipoGasto = new ArrayList<>();
            this.lstTipoGasto = this.query.getResultList();

            this.gasto.setIdTipoGasto(this.tipoGasto);
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }
    
    public void cargar_dispositivos() {
        try {
            this.query = this.em.createQuery("SELECT d FROM TiendaDispositivo d "
                    + "WHERE d.idTienda = :idTienda AND d.baja = false "
                    + "AND d.actual = true", TiendaDispositivo.class);
            this.query.setParameter("idTienda", this.tienda);
            TiendaDispositivo td = new TiendaDispositivo();
            if (!this.query.getResultList().isEmpty()) {
                td = (TiendaDispositivo) this.query.setMaxResults(1).getSingleResult();
                this.tiendaDispositivo = new TiendaDispositivo();
                this.tiendaDispositivo = td;
            }
            
        } catch (Exception e) {
            LOG.log(Level.SEVERE, e.getMessage(), e);
        }
    }
    
    private void reporte_blanco(){
        String host = MyUtil.getVariableAmbiente("main_host");
        String port = MyUtil.getVariableAmbiente("jasper_port");
        String url = MyUtil.getVariableAmbiente("path_reporte");
        String nombre_reporte = "&reportUnit=/reportes/blank";
        url = host+":"+port+"/"+url + nombre_reporte;
        this.tmpFileToPrint = url;
    }
    
    private void generarTicketVentaServer(Gasto gasto){
        try{
            String host = MyUtil.getVariableAmbiente("main_host");
            String port = MyUtil.getVariableAmbiente("jasper_port");
            String url = MyUtil.getVariableAmbiente("path_reporte");
            String nombre_reporte = "&reportUnit=/reportes/gasto&ID_GASTO="+gasto.getIdGasto(); 
            url = host+":"+port+"/"+url + nombre_reporte;
            this.tmpFileToPrint = url;
        }catch(Exception ee){
            LOG.log(Level.SEVERE, ee.getMessage(), ee);
        }
    }
    
    public void abrir_cajon_dinero(){
        try{
            if("VENTA".equals(this.gasto.getIdCaja().getIdTipoCaja().getNombre().toUpperCase())){
                reporte_blanco();
                PrimeFaces current = PrimeFaces.current();
                List<AmxPrintConf> lst = new ArrayList<>();
                AmxPrintConf impr = new AmxPrintConf();
                impr.setComputerId(this.tiendaDispositivo.getComputadoraId());
                impr.setPrinterId(this.tiendaDispositivo.getImpresoraTicketId());
                impr.setFileToPrint(this.tmpFileToPrint);
                lst.add(impr);
                this.impresionBean.setImpresion(lst);
                this.impresionBean.enviar_impresion();
            }
        }catch(Exception ee){
            LOG.log(Level.SEVERE, ee.getMessage(), ee);
        }
    }
}
