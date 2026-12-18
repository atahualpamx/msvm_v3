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
import com.misistemavendemas.entities.TipoAcabado;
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
@Named("tipoAcabadoBean")
public class TipoAcabadoBean implements Serializable {
    private static final Logger LOG = Logger.getLogger(TipoAcabadoBean.class.getCanonicalName());
    @PersistenceContext(unitName = "amx-corePU")
    private EntityManager em;
    @Resource
    private UserTransaction uTx;
    ResourceBundle bundle;
    private Query query = null;
    private Empresa empresa;
    private TipoAcabado tipoAcabado;
    private List<TipoAcabado> lstTipoAcabado;
    
    public Empresa getEmpresa() {
        return empresa;
    }

    public void setEmpresa(Empresa empresa) {
        this.empresa = empresa;
    }

    public TipoAcabado getTipoAcabado() {
        return tipoAcabado;
    }

    public void setTipoAcabado(TipoAcabado tipoAcabado) {
        this.tipoAcabado = tipoAcabado;
    }

    public List<TipoAcabado> getLstTipoAcabado() {
        return lstTipoAcabado;
    }

    public void setLstTipoAcabado(List<TipoAcabado> lstTipoAcabado) {
        this.lstTipoAcabado = lstTipoAcabado;
    }
    
    public TipoAcabadoBean() {
        tipoAcabado = new TipoAcabado();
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
//            cargarTipoAcabados();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }
    
    public void cargarTipoAcabados(){
        try {
            this.query = this.em.createQuery("SELECT p FROM TipoAcabado p WHERE p.baja = false AND p.idEmpresa = :idEmpresa ORDER BY p.descripcion", TipoAcabado.class);
            this.query.setParameter("idEmpresa", this.empresa);
            this.lstTipoAcabado = new ArrayList<>();
            this.lstTipoAcabado = this.query.getResultList();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }
    
    public List<TipoAcabado> cargarTiposAcabados(){
        try {
            this.query = this.em.createQuery("SELECT p FROM TipoAcabado p WHERE p.baja = false AND p.idEmpresa = :idEmpresa ORDER BY p.descripcion", TipoAcabado.class);
            this.query.setParameter("idEmpresa", this.empresa);
            return this.query.getResultList();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
        
        return null;
    }

    public void guardar() {
        if (this.tipoAcabado.getIdTipoAcabado()== null) {
            crear();
        } else {
            actualizar();
        }
        PrimeFaces.current().executeScript("PF('poptipoacabado').hide();");
    }
    
    public void nuevo_tipoAcabado(){
        this.tipoAcabado = new TipoAcabado();
        this.tipoAcabado.setIdEmpresa(this.empresa);
    }
    
    public void nuevo_tipoAcabado(TipoAcabado ta){
        this.tipoAcabado = ta;
        this.tipoAcabado.setIdEmpresa(this.empresa);
    }
    
    public void editar_tipoAcabado(TipoAcabado tipoAcabado){
        this.tipoAcabado = tipoAcabado;
    }
    
    public void borrar_tipoAcabado(TipoAcabado tipoAcabado){
        try {
            if(is_en_uso(tipoAcabado)){
                FacesUtil.addWarningMessage(null, this.bundle.getString("acabado_warn_baja"), "");
            }else{
                uTx.begin();
                tipoAcabado.setBaja(Boolean.TRUE);
                this.em.merge(tipoAcabado);
                uTx.commit();
                cargarTipoAcabados();
                FacesUtil.addSuccessMessage(null, this.bundle.getString("registro_baja"), "");
            }
        } catch (Exception ee) {
            try {
                uTx.rollback();
                LOG.log(Level.SEVERE, null, ee);
            } catch (IllegalStateException ex) {
                Logger.getLogger(TipoAcabadoBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SecurityException ex) {
                Logger.getLogger(TipoAcabadoBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SystemException ex) {
                Logger.getLogger(TipoAcabadoBean.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }

    private void crear() {
        try {
            uTx.begin();
            if(!is_existe(this.tipoAcabado)){
                this.tipoAcabado.setBaja(Boolean.FALSE);
                this.em.persist(this.tipoAcabado);
                this.em.flush();
                uTx.commit();
            }
           
            FacesUtil.addSuccessMessage(null, this.bundle.getString("registro_satisfactorio"), "");
        } catch (Exception ee) {
            try {
                uTx.rollback();
                LOG.log(Level.SEVERE, null, ee);
            } catch (IllegalStateException ex) {
                Logger.getLogger(TipoAcabadoBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SecurityException ex) {
                Logger.getLogger(TipoAcabadoBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SystemException ex) {
                Logger.getLogger(TipoAcabadoBean.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }

    private void actualizar() {
        try {
            uTx.begin();
            if(!is_existe(this.tipoAcabado)){
                this.em.merge(this.tipoAcabado);
                uTx.commit();
            }
            
            FacesUtil.addSuccessMessage(null, this.bundle.getString("actualizacion_satisfactoria"), "");
        } catch (Exception ee) {
            try {
                uTx.rollback();
                LOG.log(Level.SEVERE, null, ee);
            } catch (IllegalStateException ex) {
                Logger.getLogger(TipoAcabadoBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SecurityException ex) {
                Logger.getLogger(TipoAcabadoBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SystemException ex) {
                Logger.getLogger(TipoAcabadoBean.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }
    
    private Boolean is_en_uso(TipoAcabado tipoAcabado){
        try {
            this.query = this.em.createQuery("SELECT e FROM Producto e WHERE e.baja = false AND e.idTipoAcabado = :idTipoAcabado", TipoAcabado.class);
            this.query.setParameter("idTipoAcabado", tipoAcabado);  
            return (!this.query.getResultList().isEmpty());
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }
        
        return false;
    }
    
    private Boolean is_existe(TipoAcabado tipoAcabado){
        try {
            this.query = this.em.createQuery("SELECT e FROM TipoAcabado e WHERE e.baja = false AND e.descripcion = :descripcion AND e.idEmpresa = :idEmpresa", TipoAcabado.class);
            this.query.setParameter("descripcion", tipoAcabado.getDescripcion().trim());
            this.query.setParameter("idEmpresa", this.empresa);
            return (!this.query.getResultList().isEmpty());
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }
        
        return false;
    }
}