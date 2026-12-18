/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package com.misistemavendemas.bean;

import com.misistemavendemas.entities.Caja;
import com.misistemavendemas.entities.Empresa;
import com.misistemavendemas.entities.Tienda;
import com.misistemavendemas.entities.TipoCaja;
import com.misistemavendemas.entities.Usuario;
import com.misistemavendemas.util.FacesUtil;
import java.io.Serializable;
import java.util.List;
import java.util.ArrayList;
import java.util.ResourceBundle;
import java.util.logging.Level;
import java.util.logging.Logger;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import jakarta.inject.Named;
import jakarta.faces.view.ViewScoped;
import jakarta.faces.context.ExternalContext;
import jakarta.faces.context.FacesContext;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import jakarta.servlet.http.HttpSession;
import jakarta.transaction.UserTransaction;
import com.misistemavendemas.entities.CajaMovimiento;
import com.misistemavendemas.entities.TipoMovimiento;
import com.misistemavendemas.util.MyUtil;
import jakarta.inject.Inject;
import org.primefaces.PrimeFaces;

/**
 *
 * @author AtahualpaMx
 */
@ViewScoped
@Named("cajaBean")
public class CajaBean implements Serializable {
    private static final Logger LOG = Logger.getLogger(CajaBean.class.getCanonicalName());
    @jakarta.inject.Inject
    private com.misistemavendemas.services.BitacoraService bitacoraService;
    @PersistenceContext(unitName = "amx-corePU")
    private EntityManager em;
    @Resource
    private UserTransaction uTx;
    @Inject
    private ConfiguracionBean configuracionBean;
    private Query query;
    private ResourceBundle bundle;
    private Caja caja;
    private Caja cajaA;
    private Caja cajaB;
    private TipoCaja tipoCajaA;
    private TipoCaja tipoCajaB;
    private Empresa empresa;
    private Tienda tienda;
    private Usuario usuario;
    private List<Caja> lstCaja;
    private List<Caja> lstCajaA;
    private List<Caja> lstCajaB;
    private List<TipoCaja> lstTipoCaja;

    public List<Caja> getLstCajaA() {
        return lstCajaA;
    }

    public void setLstCajaA(List<Caja> lstCajaA) {
        this.lstCajaA = lstCajaA;
    }

    public List<Caja> getLstCajaB() {
        return lstCajaB;
    }

    public void setLstCajaB(List<Caja> lstCajaB) {
        this.lstCajaB = lstCajaB;
    }
    
    public TipoCaja getTipoCajaA() {
        return tipoCajaA;
    }

    public void setTipoCajaA(TipoCaja tipoCajaA) {
        this.tipoCajaA = tipoCajaA;
    }

    public TipoCaja getTipoCajaB() {
        return tipoCajaB;
    }

    public void setTipoCajaB(TipoCaja tipoCajaB) {
        this.tipoCajaB = tipoCajaB;
    }

    public Caja getCajaA() {
        return cajaA;
    }

    public void setCajaA(Caja cajaA) {
        this.cajaA = cajaA;
    }

    public Caja getCajaB() {
        return cajaB;
    }

    public void setCajaB(Caja cajaB) {
        this.cajaB = cajaB;
    }

    public Tienda getTienda() {
        return tienda;
    }

    public void setTienda(Tienda tienda) {
        this.tienda = tienda;
    }

    public Caja getCaja() {
        return caja;
    }

    public void setCaja(Caja caja) {
        this.caja = caja;
    }

    public List<Caja> getLstCaja() {
        return lstCaja;
    }

    public void setLstCaja(List<Caja> lstCaja) {
        this.lstCaja = lstCaja;
    }

    public List<TipoCaja> getLstTipoCaja() {
        return lstTipoCaja;
    }

    /**
     * Creates a new instance of CajaBean
     */
    public void setLstTipoCaja(List<TipoCaja> lstTipoCaja) {    
        this.lstTipoCaja = lstTipoCaja;
    }

    public CajaBean() {
    }
    
    @PostConstruct
    void init(){
        try {
            /* Se carga usuario desde la sesión */
            FacesContext fc = FacesContext.getCurrentInstance();
            ExternalContext ec = fc.getExternalContext();
            ec.getSession(true);
            ec.getFlash().setKeepMessages(true);
            this.bundle = ResourceBundle.getBundle("mensaje", fc.getViewRoot().getLocale());
                HttpSession session = (HttpSession) ec.getSession(false);
                usuario = (Usuario) session.getAttribute("amxUsr");
                if(usuario != null){
                    this.empresa = usuario.getIdEmpresa();
                }
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }
    
    private void cargar_catalogo(){
        try{
//            this.query = this.em.createQuery("SELECT t FROM TipoCaja t WHERE t.idEmpresa = :empresa "
//                    + "AND t.baja = false ORDER BY t.nombre", TipoCaja.class);
//            this.query.setParameter("empresa", this.empresa);
            this.query = this.em.createQuery("SELECT t FROM TipoCaja t WHERE t.baja = false ORDER BY t.nombre", TipoCaja.class);
            //this.query.setParameter("empresa", this.empresa);
            this.lstTipoCaja = new ArrayList<>();
            this.lstTipoCaja = this.query.getResultList();
        }catch(Exception ee){
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }
    
    public void nueva_caja(Tienda tienda){
        PrimeFaces current = PrimeFaces.current();
        this.caja = new Caja();
        this.caja.setIdTienda(tienda);
        this.caja.setIdUsuario(this.usuario);
        this.caja.setFechaModificacion(MyUtil.convertirToDate(configuracionBean.getConfigurationDateTime()));
        this.consecutivo_caja(this.caja);
        cargar_catalogo();
        current.executeScript("PF('popcajanew').show();");
    }
    
    public void editar_caja(Caja caja){
        PrimeFaces current = PrimeFaces.current();
        this.caja = caja;
        this.caja.setIdUsuario(this.usuario);
        this.caja.setFechaModificacion(MyUtil.convertirToDate(configuracionBean.getConfigurationDateTime()));
        cargar_catalogo();
        current.executeScript("PF('popcajanew').show();");
    }
    
   public boolean validarLimiteCajas() {
        try {
            if (this.empresa == null || this.empresa.getSuscripcion().getIdPlanVenta() == null) {
                return true;
            }

            Boolean permiteMultiples = this.empresa.getSuscripcion().getIdPlanVenta().getPermiteMultiplesCajas();

            if (Boolean.TRUE.equals(permiteMultiples)) {
                return true;
            }

            Query qCount = this.em.createQuery(
                "SELECT COUNT(c) FROM Caja c WHERE c.baja = false AND c.idTienda.idEmpresa = :idEmpresa AND c.idTienda.baja = false", 
                Long.class
            );
            qCount.setParameter("idEmpresa", this.empresa);
            Long totalCajas = (Long) qCount.getSingleResult();

            return totalCajas < 1;
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error al validar la regla de múltiples cajas en CajaBean", e);
            return false;
        }
    }

    public void guardar() {
        try {
            if (this.caja.getIdCaja() == null) {
                if (!validarLimiteCajas()) {
                    FacesUtil.addErrorMessage(null, 
                        "No es posible registrar la caja. Su plan actual solo permite contar con 1 caja de cobro.", 
                        "");
                    return;
                }
                uTx.begin();
                this.em.persist(this.caja);
            } else {
                uTx.begin();
                this.em.merge(this.caja);
            }
            this.em.flush();
            uTx.commit();
            
            if (this.tienda != null) {
                listarCajas(this.tienda);
            }
            
            FacesUtil.addSuccessMessage(null, this.bundle.getString("registro_satisfactorio"), "");
            PrimeFaces.current().executeScript("PF('popcajanew').hide();");
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
            FacesUtil.addErrorMessage(null, this.bundle.getString("error_guardar"), "");
        }
    }
    
    public List<Caja> listarCajasByTienda(Tienda tienda){
        List<Caja> lstCajaTmp = new ArrayList<>();
        try{
            this.query = this.em.createQuery("SELECT c FROM Caja c WHERE c.baja = false "
                    + "AND c.idTienda = :tienda ORDER BY c.idTipoCaja.nombre, c.idTienda.nombre, "
                    + "c.numeroCaja", Caja.class);
            this.query.setParameter("tienda", tienda);
            lstCajaTmp = this.query.getResultList();
        }catch(Exception ee){
            LOG.log(Level.SEVERE, ee.getMessage());
        }
        
        return lstCajaTmp;
    }
    
    public void listarCajas(Tienda tienda){
        this.tienda = tienda;
        this.lstCaja = new ArrayList<>();
        try{
            this.query = this.em.createQuery("SELECT c FROM Caja c WHERE c.baja = false "
                    + "AND c.idTienda = :tienda ORDER BY c.idTipoCaja.nombre, c.idTienda.nombre, "
                    + "c.numeroCaja", Caja.class);
            this.query.setParameter("tienda", tienda);
            this.lstCaja = this.query.getResultList();
        }catch(Exception ee){
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }
    
    public void listarCajas(){
        this.lstCaja = new ArrayList<>();
        try{
            this.query = this.em.createQuery("SELECT c FROM Caja c WHERE c.baja = false AND c.idTienda = :tienda "
                    + "ORDER BY c.idTipoCaja.nombre, c.idTienda.nombre, c.numeroCaja", Caja.class);
            this.query.setParameter("tienda", this.tienda);
            this.lstCaja = this.query.getResultList();
        }catch(Exception ee){
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }
    
    public void nueva_transferencia(){
        try{
            PrimeFaces current = PrimeFaces.current();
            this.tipoCajaA = new TipoCaja();
            this.tipoCajaB = new TipoCaja();
            this.cajaA = new Caja();
            this.cajaB = new Caja();
            cargar_catalogo();
            current.executeScript("PF('poptransfer').show();");
        }catch(Exception ee){
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }
    
    public void cambio_tipo_caja(){
        try{
            if(this.tipoCajaA.getIdTipoCaja() != null){
                this.query = this.em.createQuery("SELECT c FROM Caja c WHERE c.baja = false "
                        + "AND c.idTipoCaja = :tipoCaja AND c.idTienda = :tienda", Caja.class);
                this.query.setParameter("tipoCaja", this.tipoCajaA);
                this.query.setParameter("tienda", this.tienda);
                this.lstCajaA = new ArrayList<>();
                this.lstCajaA = this.query.getResultList();
            }
            
            if(this.tipoCajaB.getIdTipoCaja() != null){
                this.query = this.em.createQuery("SELECT c FROM Caja c WHERE c.baja = false "
                        + "AND c.idTipoCaja = :tipoCaja AND c.idTienda = :tienda", Caja.class);
                this.query.setParameter("tipoCaja", this.tipoCajaB);
                this.query.setParameter("tienda", this.tienda);
                this.lstCajaB = new ArrayList<>();
                this.lstCajaB = this.query.getResultList();
            }
        }catch(Exception ee){
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }
    
    public void cambio_caja(){
        try{
            if(this.cajaA.getIdCaja() != null){
                this.query = this.em.createQuery("SELECT c FROM Caja c "
                        + "WHERE c.idCaja = :idCaja", Caja.class);
                this.query.setParameter("idCaja", this.cajaA.getIdCaja());
                this.cajaA = (Caja) this.query.getSingleResult();
            }
        }catch(Exception ee){
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }
    
    public void guardar_transferencia(){
        try{
            /* Se valida que el monto */
            double montoRetirado = this.cajaB.getSaldo();
            this.query = this.em.createQuery("SELECT c FROM Caja c "
                    + "WHERE c.idCaja = :idCaja", Caja.class);
            this.query.setParameter("idCaja", this.cajaB.getIdCaja());
            this.cajaB = (Caja) this.query.getSingleResult();
            
            double saldoAnterior = this.cajaA.getSaldo();
            double saldoNuevo = (this.cajaA.getSaldo() - montoRetirado);
            uTx.begin();
            this.cajaA.setSaldo(this.cajaA.getSaldo() - montoRetirado);
            this.cajaA.setIdUsuario(this.usuario);
            this.cajaA.setFechaModificacion(MyUtil.convertirToDate(configuracionBean.getConfigurationDateTime()));
            this.em.merge(this.cajaA);
            
            /** Se registra el movimiento de caja, es este caso, siempre será 1 (Ingreso) **/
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
            cm.setIdCaja(cajaA);
            em.persist(cm);
            
            saldoAnterior = this.cajaB.getSaldo();
            saldoNuevo = (this.cajaB.getSaldo() + montoRetirado);
            this.cajaB.setSaldo(saldoNuevo);
            this.cajaB.setIdUsuario(this.usuario);
            this.cajaB.setFechaModificacion(MyUtil.convertirToDate(configuracionBean.getConfigurationDateTime()));
            this.em.merge(this.cajaB);
            
            /** Se registra el movimiento de caja, es este caso, siempre será 1 (Ingreso) **/
            this.query = em.createNamedQuery("TipoMovimiento.findByIdTipoMovimiento", TipoMovimiento.class);
            this.query.setParameter("idTipoMovimiento", 1);
            tm = new TipoMovimiento();
            tm = (TipoMovimiento) this.query.getSingleResult();

            cm = new CajaMovimiento();
            cm.setFechaMovimiento(MyUtil.convertirToDate(configuracionBean.getConfigurationDateTime()));
            cm.setIdUsuario(this.usuario);
            cm.setIdTipoMovimiento(tm);
            cm.setSaldoAnterior(saldoAnterior);
            cm.setSaldoNuevo(saldoNuevo);
            cm.setIdCaja(cajaB);
            em.persist(cm);            
            em.flush();
            uTx.commit();
            this.bitacoraService.registrar("CAJA_MOVIMIENTO", "CajaMovimiento", cm.getIdCajaMovimiento(),
                    "saldo=" + saldoAnterior, "saldo=" + saldoNuevo);
            
            PrimeFaces current = PrimeFaces.current();            
            current.executeScript("PF('poptransfer').hide();");
            FacesUtil.addSuccessMessage(null, this.bundle.getString("registro_satisfactorio"), "");
        }catch(Exception ee){
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }
    
    private void consecutivo_caja(Caja caja){
        try{
            /* Se busca el último consecutivo de la tienda */
            Integer consecutivo = null;
            try{
                consecutivo = this.em.createQuery("SELECT c.numeroCaja FROM Caja c WHERE c.idTienda = :tienda ORDER BY c.numeroCaja DESC", Integer.class)
                        .setParameter("tienda", caja.getIdTienda())
                        .setMaxResults(1)
                        .getSingleResult();
            }catch(Exception ee){}
            if(consecutivo == null)
            {
                consecutivo = 1;
            }else{
                consecutivo = consecutivo+1;
            }
            caja.setNumeroCaja(consecutivo);
        }catch(Exception ee){
            LOG.log(Level.SEVERE, null, ee);
        }
    }
}
