/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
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
import com.misistemavendemas.entities.ProductoColorTipoMaterial;
import com.misistemavendemas.util.FacesUtil;
import java.util.ResourceBundle;
import jakarta.faces.context.ExternalContext;
import jakarta.faces.context.FacesContext;
import jakarta.servlet.http.HttpSession;
import com.misistemavendemas.entities.TipoMaterial;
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
@Named("tipoMaterialBean")
public class TipoMaterialBean implements Serializable {
    private static final Logger LOG = Logger.getLogger(TipoMaterialBean.class.getCanonicalName());
    @PersistenceContext(unitName = "amx-corePU")
    private EntityManager em;
    @Resource
    private UserTransaction uTx;
    ResourceBundle bundle;
    private Query query = null;
    private Empresa empresa;
    private TipoMaterial tipoMaterial;
    private List<TipoMaterial> lstTipoMaterial;
    
    public Empresa getEmpresa() {
        return empresa;
    }

    public void setEmpresa(Empresa empresa) {
        this.empresa = empresa;
    }

    public TipoMaterial getTipoMaterial() {
        return tipoMaterial;
    }

    public void setTipoMaterial(TipoMaterial tipoMaterial) {
        this.tipoMaterial = tipoMaterial;
    }

    public List<TipoMaterial> getLstTipoMaterial() {
        return lstTipoMaterial;
    }

    public void setLstTipoMaterial(List<TipoMaterial> lstTipoMaterial) {
        this.lstTipoMaterial = lstTipoMaterial;
    }
    
    public TipoMaterialBean() {
        tipoMaterial = new TipoMaterial();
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
//            cargarTipoMaterials();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }
    
    public void cargarTipoMaterials(){
        try {
            this.query = this.em.createQuery("SELECT p FROM TipoMaterial p WHERE p.baja = false "
                    + "AND p.idEmpresa = :idEmpresa ORDER BY p.nombre", TipoMaterial.class);
            this.query.setParameter("idEmpresa", this.empresa);
            this.lstTipoMaterial = new ArrayList<>();
            this.lstTipoMaterial = this.query.getResultList();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }
    
    public List<TipoMaterial> cargarTiposMaterials(){
        try {
            this.query = this.em.createQuery("SELECT p FROM TipoMaterial p WHERE p.baja = false AND p.idEmpresa = :idEmpresa ORDER BY p.nombre", TipoMaterial.class);
            this.query.setParameter("idEmpresa", this.empresa);
            return this.query.getResultList();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
        
        return null;
    }
    
    public List<TipoMaterial> cargarTiposMateriales(Producto producto){
        List<TipoMaterial> lstTM = new ArrayList<>();
        try {
            this.query = this.em.createQuery("SELECT DISTINCT(p.idTipoMaterial) FROM ProductoColorTipoMaterial p "
                    + "WHERE p.baja = false AND p.idProducto = :idProducto ORDER BY p.idTipoMaterial.nombre", ProductoColorTipoMaterial.class);
            this.query.setParameter("idProducto", producto);
            lstTM = this.query.getResultList();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }        
        return lstTM;
    }

    public void guardar() {
        if (this.tipoMaterial.getIdTipoMaterial()== null) {
            crear();
        } else {
            actualizar();
        }
        PrimeFaces.current().executeScript("PF('popmaterial').hide();");
    }
    
    public void nuevo_tipoMaterial(){
        this.tipoMaterial = new TipoMaterial();
        this.tipoMaterial.setIdEmpresa(this.empresa);
    }
    
    public void nuevo_tipoMaterial(TipoMaterial tipoMaterial){
        this.tipoMaterial = tipoMaterial;
        this.tipoMaterial.setIdEmpresa(this.empresa);
    }
    
    public void editar_tipoMaterial(TipoMaterial tipoMaterial){
        this.tipoMaterial = tipoMaterial;
    }
    
    public void borrar_tipoMaterial(TipoMaterial tipoMaterial){
        try {
            uTx.begin();
            tipoMaterial.setBaja(Boolean.TRUE);
            this.em.merge(tipoMaterial);
            uTx.commit();
            cargarTipoMaterials();
            FacesUtil.addSuccessMessage(null, this.bundle.getString("registro_baja"), "");
        } catch (Exception ee) {
            try {
                uTx.rollback();
                LOG.log(Level.SEVERE, null, ee);
            } catch (IllegalStateException ex) {
                Logger.getLogger(TipoMaterialBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SecurityException ex) {
                Logger.getLogger(TipoMaterialBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SystemException ex) {
                Logger.getLogger(TipoMaterialBean.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }

    private void crear() {
        try {
            if(!is_existe(this.tipoMaterial)){
                uTx.begin();
                this.tipoMaterial.setBaja(Boolean.FALSE);
                this.em.persist(this.tipoMaterial);
                this.em.flush();
                uTx.commit();
            }
           
            FacesUtil.addSuccessMessage(null, this.bundle.getString("registro_satisfactorio"), "");
        } catch (Exception ee) {
            try {
                uTx.rollback();
                LOG.log(Level.SEVERE, null, ee);
            } catch (IllegalStateException ex) {
                Logger.getLogger(TipoMaterialBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SecurityException ex) {
                Logger.getLogger(TipoMaterialBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SystemException ex) {
                Logger.getLogger(TipoMaterialBean.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }

    private void actualizar() {
        try {
            if(!is_existe(this.tipoMaterial)){
                uTx.begin();
                this.em.merge(this.tipoMaterial);
                uTx.commit();
            }
            
            FacesUtil.addSuccessMessage(null, this.bundle.getString("actualizacion_satisfactoria"), "");
        } catch (Exception ee) {
            try {
                uTx.rollback();
                LOG.log(Level.SEVERE, null, ee);
            } catch (IllegalStateException ex) {
                Logger.getLogger(TipoMaterialBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SecurityException ex) {
                Logger.getLogger(TipoMaterialBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SystemException ex) {
                Logger.getLogger(TipoMaterialBean.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }
        
    private Boolean is_existe(TipoMaterial tipoMaterial){
        try {
            this.query = this.em.createQuery("SELECT e FROM TipoMaterial e WHERE e.baja = false AND e.nombre = :nombre AND e.idEmpresa = :idEmpresa", TipoMaterial.class);
            this.query.setParameter("nombre", tipoMaterial.getNombre().trim());
            this.query.setParameter("idEmpresa", this.empresa);
            return (this.query.getResultList().size() > 0);
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }
        
        return false;
    }
}