package com.misistemavendemas.bean;

import com.misistemavendemas.entities.Empresa;
import com.misistemavendemas.util.MyUtil;
import com.misistemavendemas.entities.Marca;
import com.misistemavendemas.entities.Producto;
import com.misistemavendemas.entities.Promocion;
import com.misistemavendemas.entities.PromocionRegla;
import com.misistemavendemas.entities.Usuario;
import com.misistemavendemas.util.FacesUtil;
import jakarta.inject.Named;
import jakarta.faces.view.ViewScoped;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.ResourceBundle;
import java.util.logging.Level;
import java.util.logging.Logger;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import jakarta.faces.context.ExternalContext;
import jakarta.faces.context.FacesContext;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import jakarta.servlet.http.HttpSession;
import jakarta.transaction.UserTransaction;
import org.primefaces.PrimeFaces;

@Named(value = "promocionBean")
@ViewScoped
public class PromocionBean implements Serializable {
    @Inject private ConfiguracionBean configuracionBean;
    @Inject private MarcaBean marcaBean;
    @Inject private ProductoBean productoBean;
    private static final Logger LOG = Logger.getLogger(PromocionBean.class.getCanonicalName());
    @jakarta.inject.Inject
    private com.misistemavendemas.services.BitacoraService bitacoraService;
    @PersistenceContext(unitName = "amx-corePU")
    private EntityManager em;
    @Resource
    private UserTransaction uTx;
    ResourceBundle bundleMessage;
    ResourceBundle bundleLabel;    
    private Query query = null;
    private Usuario usuario;
    private Empresa empresa;
    private List<Promocion> lstPromociones;
    private List<Marca> lstMarca;
    private List<Producto> lstProducto;
    private Promocion promocion;
    private PromocionRegla regla;
    private Date fechaActual;    

    public Date getFechaActual() {
        return fechaActual;
    }

    public void setFechaActual(Date fechaActual) {
        this.fechaActual = fechaActual;
    }
    
    public List<Marca> getLstMarca() {
        return lstMarca;
    }

    public void setLstMarca(List<Marca> lstMarca) {
        this.lstMarca = lstMarca;
    }

    public List<Producto> getLstProducto() {
        return lstProducto;
    }

    public void setLstProducto(List<Producto> lstProducto) {
        this.lstProducto = lstProducto;
    }

    public PromocionRegla getRegla() {
        return regla;
    }

    public void setRegla(PromocionRegla regla) {
        this.regla = regla;
    }
    
    public List<Promocion> getLstPromociones() {
        return lstPromociones;
    }

    public void setLstPromociones(List<Promocion> lstPromociones) {
        this.lstPromociones = lstPromociones;
    }

    public Promocion getPromocion() {
        return promocion;
    }

    public void setPromocion(Promocion promocion) {
        this.promocion = promocion;
    }
        
    public PromocionBean() {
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
            }
            
            this.fechaActual = MyUtil.convertirToDate(configuracionBean.getConfigurationDateTime());
            Calendar cal = Calendar.getInstance();
            cal.setTime(this.fechaActual);
            cal.add(Calendar.DAY_OF_MONTH, -1);
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }
    
    public void cargar_promociones(){
        try{
            this.query = this.em.createQuery("SELECT p FROM Promocion p WHERE p.idEmpresa = :empresa AND p.baja = false ORDER BY p.fechaInicio", Promocion.class)
                    .setParameter("empresa", this.empresa);
            this.lstPromociones = this.query.getResultList();
        }catch(Exception ee){
            
        }
    }
    
    public void nuevo() {
        this.promocion = new Promocion();
        this.promocion.setActiva(true);
        this.promocion.setBaja(false);
        this.promocion.setFechaInicio(new java.util.Date());
        this.promocion.setIdEmpresa(this.empresa);

        this.regla = new PromocionRegla();
        this.regla.setAplicaOfertas(false);
        this.regla.setIdPromocion(this.promocion);

        cargar_catalogos();
        PrimeFaces.current().executeScript("PF('poppromocion').show();");
    }
    
    public void editar(Promocion pr){
        this.promocion = pr;
        this.regla = pr.getPromocionReglaList().get(0);
        cargar_catalogos();
        PrimeFaces.current().executeScript("PF('poppromocion').show();");
    }
    
    public void borrar(Promocion pr){
        try{
            uTx.begin();
            pr.setBaja(Boolean.TRUE);
            em.merge(pr);
            uTx.commit();
            this.bitacoraService.registrar("PROMOCION_BAJA", "Promocion", com.misistemavendemas.auditoria.AuditoriaUtil.id(pr), "baja=false", "baja=true");
            
            cargar_promociones();
        }catch(Exception ee){
             LOG.log(Level.SEVERE, "Error al guardar: {0}", ee.getMessage());
        }
    }
    
    private void cargar_catalogos(){
        this.lstMarca = new ArrayList<>();
        this.lstMarca = this.marcaBean.cargarMarcass();
    }
    
    public void cambio_marca() {
        try {
           this.lstProducto = this.productoBean.cargarProductos(this.regla.getIdMarca());
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }
    
    public void guardar() {
        try {
            if(this.promocion.getIdPromocion() == null){
                crear();
            }else{
                actualizar();
            }
            
            cargar_promociones(); // Refrescar tabla
            FacesUtil.addSuccessMessage(null, this.bundleMessage.getString("registro_satisfactorio"), "");
            PrimeFaces.current().executeScript("PF('poppromocion').hide();");
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error al guardar: {0}", e.getMessage());
            try {
                uTx.rollback();
            } catch (Exception ex) {
            }
        }
    }
    
    public void activar_desactivar(Promocion pro){
        try{
            uTx.begin();
            em.merge(pro);
            uTx.commit();
            this.bitacoraService.registrar("PROMOCION_ACTIVA_CAMBIO", "Promocion", com.misistemavendemas.auditoria.AuditoriaUtil.id(pro), null, com.misistemavendemas.auditoria.AuditoriaUtil.resumen(com.misistemavendemas.auditoria.AuditoriaUtil.foto(pro)));
        }catch(Exception ee){
             LOG.log(Level.SEVERE, "Error al guardar: {0}", ee.getMessage());
        }
    }
    
    private void crear(){
        try {
            uTx.begin();
            // Persistir cabecera
            em.persist(this.promocion);

            // Persistir regla asociada
            this.regla.setIdPromocion(this.promocion);
            em.persist(this.regla);

            uTx.commit();
            this.bitacoraService.registrarAlta("PROMOCION_ALTA", "Promocion", com.misistemavendemas.auditoria.AuditoriaUtil.id(this.promocion), com.misistemavendemas.auditoria.AuditoriaUtil.foto(this.promocion));
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error al guardar: {0}", e.getMessage());
            try {
                uTx.rollback();
            } catch (Exception ex) {
            }
        }
    }
    
    private void actualizar(){
        try {
            java.util.Map<String, String> antesAud = this.bitacoraService.fotoActual(com.misistemavendemas.entities.Promocion.class, com.misistemavendemas.auditoria.AuditoriaUtil.id(this.promocion));
            uTx.begin();
            // Persistir cabecera
            em.merge(this.promocion);
            // Persistir regla asociada
            this.regla.setIdPromocion(this.promocion);
            em.merge(this.regla);
            uTx.commit();
            this.bitacoraService.registrarCambio("PROMOCION_MODIFICADA", "Promocion", com.misistemavendemas.auditoria.AuditoriaUtil.id(this.promocion), antesAud, com.misistemavendemas.auditoria.AuditoriaUtil.foto(this.promocion));
            // Enviar mensaje de éxito (usando bundleMessage si está disponible)
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error al guardar: {0}", e.getMessage());
            try {
                uTx.rollback();
            } catch (Exception ex) {
            }
        }
    }
}
