package com.misistemavendemas.bean;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import jakarta.annotation.PostConstruct;
import jakarta.inject.Named;
import jakarta.faces.view.ViewScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import com.misistemavendemas.entities.Empresa;
import com.misistemavendemas.entities.Producto;
import com.misistemavendemas.util.FacesUtil;
import java.util.ResourceBundle;
import jakarta.faces.context.ExternalContext;
import jakarta.faces.context.FacesContext;
import jakarta.servlet.http.HttpSession;
import com.misistemavendemas.entities.TipoSuela;
import com.misistemavendemas.entities.Usuario;
import jakarta.annotation.Resource;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.SystemException;
import jakarta.transaction.UserTransaction;
import org.primefaces.PrimeFaces;

/**
 *
 * @author ATahualpa
 */
@ViewScoped
@Named("tipoSuelaBean")
public class TipoSuelaBean implements Serializable {
    private static final Logger LOG = Logger.getLogger(TipoSuelaBean.class.getCanonicalName());
    @PersistenceContext(unitName = "amx-corePU")
    private EntityManager em;
    @Resource
    private UserTransaction uTx;
    ResourceBundle bundle;
    private Query query = null;
    private Empresa empresa;
    private TipoSuela tipoSuela;
    private List<TipoSuela> lstTipoSuela;
    
    public Empresa getEmpresa() {
        return empresa;
    }

    public void setEmpresa(Empresa empresa) {
        this.empresa = empresa;
    }

    public TipoSuela getTipoSuela() {
        return tipoSuela;
    }

    public void setTipoSuela(TipoSuela tipoSuela) {
        this.tipoSuela = tipoSuela;
    }

    public List<TipoSuela> getLstTipoSuela() {
        return lstTipoSuela;
    }

    public void setLstTipoSuela(List<TipoSuela> lstTipoSuela) {
        this.lstTipoSuela = lstTipoSuela;
    }
    
    public TipoSuelaBean() {
        tipoSuela = new TipoSuela();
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
//            if (!fc.isPostback()) {
                HttpSession session = (HttpSession) ec.getSession(false);
                Usuario usuario = (Usuario) session.getAttribute("amxUsr");
                if(usuario != null){
                    this.empresa = usuario.getIdEmpresa();
                }
//            }
//            cargarTipoSuelas();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }
    
    public void cargarTipoSuelas(){
        try {
            this.query = this.em.createQuery("SELECT p FROM TipoSuela p WHERE p.baja = false "
                    + "AND p.idEmpresa = :idEmpresa ORDER BY p.descripcion", TipoSuela.class);
            this.query.setParameter("idEmpresa", this.empresa);
            this.lstTipoSuela = new ArrayList<>();
            this.lstTipoSuela = this.query.getResultList();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }
    
    public List<TipoSuela> cargarTiposSuelas(){
        try {
            this.query = this.em.createQuery("SELECT p FROM TipoSuela p WHERE p.baja = false "
                    + "AND p.idEmpresa = :idEmpresa ORDER BY p.descripcion", TipoSuela.class);
            this.query.setParameter("idEmpresa", this.empresa);
            return this.query.getResultList();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
        
        return null;
    }

    public void guardar() {
        if (this.tipoSuela.getIdTipoSuela()== null) {
            crear();
        } else {
            actualizar();
        }
        PrimeFaces.current().executeScript("PF('poptiposuela').hide();");
    }
    
    public void nuevo_tipoSuela(){
        this.tipoSuela = new TipoSuela();
        this.tipoSuela.setIdEmpresa(this.empresa);
    }
    
    public void nuevo_tipoSuela(TipoSuela suela){
        this.tipoSuela = suela;
        this.tipoSuela.setIdEmpresa(this.empresa);
    }
    
    public void editar_tipoSuela(TipoSuela tipoSuela){
        this.tipoSuela = tipoSuela;
    }
    
    public void borrar_tipoSuela(TipoSuela tipoSuela){
        try {
            if(is_en_uso(tipoSuela)){
                FacesUtil.addWarningMessage(null, this.bundle.getString("suela_warn_baja"), "");
            }else{
                uTx.begin();
                tipoSuela.setBaja(Boolean.TRUE);
                this.em.merge(tipoSuela);
                uTx.commit();
                cargarTipoSuelas();
                FacesUtil.addSuccessMessage(null, this.bundle.getString("registro_baja"), "");
            }
        } catch (Exception ee) {
            try {
                uTx.rollback();
                LOG.log(Level.SEVERE, null, ee);
            } catch (IllegalStateException ex) {
                Logger.getLogger(TipoSuelaBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SecurityException ex) {
                Logger.getLogger(TipoSuelaBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SystemException ex) {
                Logger.getLogger(TipoSuelaBean.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }

    private void crear() {
        try {
            
            if(!is_existe(this.tipoSuela)){
                uTx.begin();
                this.tipoSuela.setBaja(Boolean.FALSE);
                this.em.persist(this.tipoSuela);
                this.em.flush();
                uTx.commit();
            }
           
            FacesUtil.addSuccessMessage(null, this.bundle.getString("registro_satisfactorio"), "");
        } catch (Exception ee) {
            try {
                uTx.rollback();
                LOG.log(Level.SEVERE, null, ee);
            } catch (IllegalStateException ex) {
                Logger.getLogger(TipoSuelaBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SecurityException ex) {
                Logger.getLogger(TipoSuelaBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SystemException ex) {
                Logger.getLogger(TipoSuelaBean.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }

    private void actualizar() {
        try {
            if(!is_existe(this.tipoSuela)){
                uTx.begin();
                this.em.merge(this.tipoSuela);
                uTx.commit();
            }
            
            FacesUtil.addSuccessMessage(null, this.bundle.getString("actualizacion_satisfactoria"), "");
        } catch (Exception ee) {
            try {
                uTx.rollback();
                LOG.log(Level.SEVERE, null, ee);
            } catch (IllegalStateException ex) {
                Logger.getLogger(TipoSuelaBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SecurityException ex) {
                Logger.getLogger(TipoSuelaBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SystemException ex) {
                Logger.getLogger(TipoSuelaBean.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }
    
    private Boolean is_en_uso(TipoSuela tipoSuela){
        try {
            this.query = this.em.createQuery("SELECT e FROM Producto e WHERE e.baja = false "
                    + "AND e.idTipoSuela = :idTipoSuela", Producto.class);
            this.query.setParameter("idTipoSuela", tipoSuela);  
            return (!this.query.getResultList().isEmpty());
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }
        
        return false;
    }
    
    private Boolean is_existe(TipoSuela tipoSuela){
        try {
            this.query = this.em.createQuery("SELECT e FROM TipoSuela e WHERE e.baja = false "
                    + "AND e.descripcion = :descripcion AND e.idEmpresa = :idEmpresa", TipoSuela.class);
            this.query.setParameter("descripcion", tipoSuela.getDescripcion().trim());
            this.query.setParameter("idEmpresa", this.empresa);
            return (!this.query.getResultList().isEmpty());
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }
        
        return false;
    }
}