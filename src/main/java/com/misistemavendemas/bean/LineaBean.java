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
import com.misistemavendemas.entities.Linea;
import com.misistemavendemas.entities.Producto;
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
@Named("lineaBean")
public class LineaBean implements Serializable {
    private static final Logger LOG = Logger.getLogger(LineaBean.class.getCanonicalName());
    @PersistenceContext(unitName = "amx-corePU")
    private EntityManager em;
    @Resource
    private UserTransaction uTx;
    ResourceBundle bundle;
    private Query query = null;
    private Empresa empresa;
    private Linea linea;
    private List<Linea> lstLinea;
    
    public Empresa getEmpresa() {
        return empresa;
    }

    public void setEmpresa(Empresa empresa) {
        this.empresa = empresa;
    }

    public Linea getLinea() {
        return linea;
    }

    public void setLinea(Linea linea) {
        this.linea = linea;
    }

    public List<Linea> getLstLinea() {
        return lstLinea;
    }

    public void setLstLinea(List<Linea> lstLinea) {
        this.lstLinea = lstLinea;
    }
    
    public LineaBean() {
        linea = new Linea();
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
//            cargarLineas();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }
    
    public void cargarLineas(){
        try {
            this.query = this.em.createQuery("SELECT p FROM Linea p "
                    + "WHERE p.baja = false AND p.idEmpresa = :idEmpresa "
                    + "ORDER BY p.descripcion", Linea.class);
            this.query.setParameter("idEmpresa", this.empresa);
            this.lstLinea = new ArrayList<>();
            this.lstLinea = this.query.getResultList();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }
    
    public List<Linea> cargarLineass(){
        try {
            this.query = this.em.createQuery("SELECT p FROM Linea p "
                    + "WHERE p.baja = false AND p.idEmpresa = :idEmpresa "
                    + "ORDER BY p.descripcion", Linea.class);
            this.query.setParameter("idEmpresa", this.empresa);
            return this.query.getResultList();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
        
        return null;
    }

    public void guardar() {
        if (this.linea.getIdLinea()== null) {
            crear();
        } else {
            actualizar();
        }
        PrimeFaces.current().executeScript("PF('poplinea').hide();");
    }
    
    public void nuevo_linea(){
        this.linea = new Linea();
        this.linea.setIdEmpresa(this.empresa);
    }
    
    public void nuevo_linea(Linea linea){
        this.linea = linea;
        this.linea.setIdEmpresa(this.empresa);
    }
    
    public void editar_linea(Linea linea){
        this.linea = linea;
    }
    
    public void borrar_linea(Linea linea){
        try {
            if(is_en_uso(linea)){
                FacesUtil.addWarningMessage(null, this.bundle.getString("linea_warn_baja"), "");
            }else{
                uTx.begin();
                linea.setBaja(Boolean.TRUE);
                this.em.merge(linea);
                uTx.commit();
                cargarLineas();
                FacesUtil.addSuccessMessage(null, this.bundle.getString("registro_baja"), "");
            }
        } catch (Exception ee) {
            try {
                uTx.rollback();
                LOG.log(Level.SEVERE, null, ee);
            } catch (IllegalStateException ex) {
                Logger.getLogger(LineaBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SecurityException ex) {
                Logger.getLogger(LineaBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SystemException ex) {
                Logger.getLogger(LineaBean.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }

    private void crear() {
        try {
            if(!is_existe(this.linea)){
                uTx.begin();
                this.linea.setBaja(Boolean.FALSE);
                this.em.persist(this.linea);
                this.em.flush();
                uTx.commit();
            }
           
            FacesUtil.addSuccessMessage(null, this.bundle.getString("registro_satisfactorio"), "");
        } catch (Exception ee) {
            try {
                uTx.rollback();
                LOG.log(Level.SEVERE, null, ee);
            } catch (IllegalStateException ex) {
                Logger.getLogger(LineaBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SecurityException ex) {
                Logger.getLogger(LineaBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SystemException ex) {
                Logger.getLogger(LineaBean.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }

    private void actualizar() {
        try {
            if(!is_existe(this.linea)){
                uTx.begin();
                this.em.merge(this.linea);
                uTx.commit();
            }
            
            FacesUtil.addSuccessMessage(null, this.bundle.getString("actualizacion_satisfactoria"), "");
        } catch (Exception ee) {
            try {
                uTx.rollback();
                LOG.log(Level.SEVERE, null, ee);
            } catch (IllegalStateException ex) {
                Logger.getLogger(LineaBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SecurityException ex) {
                Logger.getLogger(LineaBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SystemException ex) {
                Logger.getLogger(LineaBean.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }
    
    private Boolean is_en_uso(Linea linea){
        try {
            this.query = this.em.createQuery("SELECT e FROM Producto e WHERE e.baja = false "
                    + "AND e.idLinea = :idLinea", Producto.class);
            this.query.setParameter("idLinea", linea);  
            return (!this.query.getResultList().isEmpty());
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }
        
        return false;
    }
    
    private Boolean is_existe(Linea linea){
        try {
            this.query = this.em.createQuery("SELECT e FROM Linea e "
                    + "WHERE e.baja = false AND e.descripcion = :nombre "
                    + "AND e.idEmpresa = :idEmpresa", Linea.class);
            this.query.setParameter("nombre", linea.getDescripcion().trim());
            this.query.setParameter("idEmpresa", this.empresa);
            return (!this.query.getResultList().isEmpty());
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }
        
        return false;
    }
}