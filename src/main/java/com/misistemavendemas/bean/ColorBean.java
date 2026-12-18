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
import com.misistemavendemas.util.FacesUtil;
import java.util.ResourceBundle;
import jakarta.faces.context.ExternalContext;
import jakarta.faces.context.FacesContext;
import jakarta.servlet.http.HttpSession;
import com.misistemavendemas.entities.Color;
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
@Named("colorBean")
public class ColorBean implements Serializable {
    private static final Logger LOG = Logger.getLogger(ColorBean.class.getCanonicalName());
   @PersistenceContext(unitName = "amx-corePU")
    private EntityManager em;
    @Resource
    private UserTransaction uTx;
    ResourceBundle bundle;
    private Query query = null;
    private Empresa empresa;
    private Color color;
    private List<Color> lstColor;
    
    public Empresa getEmpresa() {
        return empresa;
    }

    public void setEmpresa(Empresa empresa) {
        this.empresa = empresa;
    }

    public Color getColor() {
        return color;
    }

    public void setColor(Color color) {
        this.color = color;
    }

    public List<Color> getLstColor() {
        return lstColor;
    }

    public void setLstColor(List<Color> lstColor) {
        this.lstColor = lstColor;
    }
    
    public ColorBean() {
        color = new Color();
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
//            cargarColors();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }
    
    public void cargarColors(){
        try {
            this.query = this.em.createQuery("SELECT p FROM Color p "
                    + "WHERE p.baja = false AND p.idEmpresa = :idEmpresa "
                    + "ORDER BY p.nombre", Color.class);
            this.query.setParameter("idEmpresa", this.empresa);
            this.lstColor = new ArrayList<>();
            this.lstColor = this.query.getResultList();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }
    
    public List<Color> cargarColores(){
        try {
            this.query = this.em.createQuery("SELECT p FROM Color p "
                    + "WHERE p.baja = false AND p.idEmpresa = :idEmpresa "
                    + "ORDER BY p.nombre", Color.class);
            this.query.setParameter("idEmpresa", this.empresa);
            return this.query.getResultList();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
        
        return null;
    }

    public void guardar() {
        if (this.color.getIdColor()== null) {
            crear();
        } else {
            actualizar();
        }
        PrimeFaces.current().executeScript("PF('popcolor').hide();");
    }
    
    public void nuevo_color(){
        this.color = new Color();
        this.color.setIdEmpresa(this.empresa);
    }
    
    public void nuevo_color(Color color){
        this.color = color;
        this.color.setIdEmpresa(this.empresa);
    }
    
    public void editar_color(Color color){
        this.color = color;
    }
    
    public void borrar_color(Color color){
        try {
            if(is_en_uso(color)){
                FacesUtil.addWarningMessage(null, bundle.getString("col_warn_baja"), "");
            }else{
                uTx.begin();
                color.setBaja(Boolean.TRUE);
                this.em.merge(color);
                uTx.commit();
                cargarColors();
                FacesUtil.addSuccessMessage(null, bundle.getString("registro_baja"), "");
            }
        } catch (Exception ee) {
            try {
                uTx.rollback();
            } catch (IllegalStateException ex) {
                Logger.getLogger(ColorBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SecurityException ex) {
                Logger.getLogger(ColorBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SystemException ex) {
                Logger.getLogger(ColorBean.class.getName()).log(Level.SEVERE, null, ex);
            }
            LOG.log(Level.SEVERE, null, ee);
        }
    }

    private void crear() {
        try {
            if(!is_existe(this.color)){
                uTx.begin();
                this.color.setBaja(Boolean.FALSE);
                this.em.persist(this.color);
                this.em.flush();
                uTx.commit();
            }
           
            FacesUtil.addSuccessMessage(null, this.bundle.getString("registro_satisfactorio"), "");
        } catch (Exception ee) {
            try {
                uTx.rollback();
            } catch (IllegalStateException ex) {
                Logger.getLogger(ColorBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SecurityException ex) {
                Logger.getLogger(ColorBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SystemException ex) {
                Logger.getLogger(ColorBean.class.getName()).log(Level.SEVERE, null, ex);
            }
            LOG.log(Level.SEVERE, null, ee);
        }
    }

    private void actualizar() {
        try {
            if(!is_existe(this.color)){
                uTx.begin();
                this.em.merge(this.color);
                uTx.commit();
            }            
            FacesUtil.addSuccessMessage(null, bundle.getString("actualizacion_satisfactoria"), "");
        } catch (Exception ee) {
            try {
                uTx.rollback();
            } catch (IllegalStateException ex) {
                Logger.getLogger(ColorBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SecurityException ex) {
                Logger.getLogger(ColorBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SystemException ex) {
                Logger.getLogger(ColorBean.class.getName()).log(Level.SEVERE, null, ex);
            }
            LOG.log(Level.SEVERE, null, ee);
        }
    }
    
    private Boolean is_en_uso(Color color){
        try {
            this.query = this.em.createQuery("SELECT e FROM Color e WHERE e.baja = false "
                    + "AND e.idColor = :idColor", Color.class);
            this.query.setParameter("idColor", color);  
            return (this.query.getResultList().size() > 0);
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }
        
        return false;
    }
    
    private Boolean is_existe(Color color){
        try {
            this.query = this.em.createQuery("SELECT e FROM Color e WHERE e.baja = false "
                    + "AND e.nombre = :nombre AND e.idEmpresa = :idEmpresa", Color.class);
            this.query.setParameter("nombre", color.getNombre().trim());
            this.query.setParameter("idEmpresa", this.empresa);
            return (this.query.getResultList().size() > 0);
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }
        
        return false;
    }
}