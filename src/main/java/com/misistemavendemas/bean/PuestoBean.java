/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package com.misistemavendemas.bean;

import com.misistemavendemas.entities.Empleado;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import jakarta.annotation.PostConstruct;
import jakarta.inject.Named;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import com.misistemavendemas.entities.Empresa;
import com.misistemavendemas.util.FacesUtil;
import java.util.ResourceBundle;
import jakarta.faces.context.ExternalContext;
import jakarta.faces.context.FacesContext;
import jakarta.servlet.http.HttpSession;
import com.misistemavendemas.entities.Puesto;
import com.misistemavendemas.entities.Usuario;
import jakarta.annotation.Resource;
import jakarta.faces.view.ViewScoped;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.SystemException;
import jakarta.transaction.UserTransaction;
import org.primefaces.PrimeFaces;

/**
 *
 * @author ATahualpa
 */
@ViewScoped
@Named("puestoBean")
public class PuestoBean implements Serializable {
    private static final Logger LOG = Logger.getLogger(PuestoBean.class.getCanonicalName());
    @PersistenceContext(unitName = "amx-corePU")
    private EntityManager em;
    @Resource
    private UserTransaction uTx;
    ResourceBundle bundle;
    private Query query = null;
    private Empresa empresa;
    private Puesto puesto;
    private List<Puesto> lstPuesto;
    
    public Empresa getEmpresa() {
        return empresa;
    }

    public void setEmpresa(Empresa empresa) {
        this.empresa = empresa;
    }

    public Puesto getPuesto() {
        return puesto;
    }

    public void setPuesto(Puesto puesto) {
        this.puesto = puesto;
    }

    public List<Puesto> getLstPuesto() {
        return lstPuesto;
    }

    public void setLstPuesto(List<Puesto> lstPuesto) {
        this.lstPuesto = lstPuesto;
    }
    
    public PuestoBean() {
        puesto = new Puesto();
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
            cargarPuestos();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }
    
    public void cargarPuestos(){
        try {
            this.query = this.em.createQuery("SELECT p FROM Puesto p WHERE p.baja = false AND p.idEmpresa = :idEmpresa "
                    + "ORDER BY p.descripcion", Puesto.class);
            this.query.setParameter("idEmpresa", this.empresa);
            this.lstPuesto = new ArrayList<>();
            this.lstPuesto = this.query.getResultList();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void guardar() {
        if (this.puesto.getIdPuesto()== null) {
            crear();
        } else {
            actualizar();
        }
    }
    
    public void nuevo_puesto(){
        this.puesto = new Puesto();
        this.puesto.setIdEmpresa(this.empresa);
        this.puesto.setBaja(Boolean.FALSE);
        PrimeFaces current = PrimeFaces.current();
        current.executeScript("PF('poppuesto').show();");
    }
    
    public void editar_puesto(Puesto puesto){
        this.puesto = puesto;
        PrimeFaces current = PrimeFaces.current();
        current.executeScript("PF('poppuesto').show();");
    }
    
    public void borrar_puesto(Puesto puesto){
        try {
            if(is_en_uso(puesto)){
                FacesUtil.addWarningMessage(null, this.bundle.getString("puesto_warn_baja"), "");
            }else{
                uTx.begin();
                puesto.setBaja(Boolean.TRUE);
                this.em.merge(puesto);
                uTx.commit();
                cargarPuestos();
                FacesUtil.addSuccessMessage(null, this.bundle.getString("registro_baja"), "");
            }
        } catch (Exception ee) {
            try {
                uTx.rollback();
                LOG.log(Level.SEVERE, null, ee);
            } catch (IllegalStateException ex) {
                Logger.getLogger(PuestoBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SecurityException ex) {
                Logger.getLogger(PuestoBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SystemException ex) {
                Logger.getLogger(PuestoBean.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }

    private void crear() {
        try {
            uTx.begin();
            this.puesto.setBaja(Boolean.FALSE);
            this.em.persist(this.puesto);
            this.em.flush();
            uTx.commit();
            FacesUtil.addSuccessMessage(null, this.bundle.getString("registro_satisfactorio"), "");
        } catch (Exception ee) {
            try {
                uTx.rollback();
                LOG.log(Level.SEVERE, null, ee);
            } catch (IllegalStateException ex) {
                Logger.getLogger(PuestoBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SecurityException ex) {
                Logger.getLogger(PuestoBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SystemException ex) {
                Logger.getLogger(PuestoBean.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }

    private void actualizar() {
        try {
            uTx.begin();
            this.em.merge(this.puesto);
            uTx.commit();
            FacesUtil.addSuccessMessage(null, this.bundle.getString("actualizacion_satisfactoria"), "");
        } catch (Exception ee) {
            try {
                uTx.rollback();
                LOG.log(Level.SEVERE, null, ee);
            } catch (IllegalStateException ex) {
                Logger.getLogger(PuestoBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SecurityException ex) {
                Logger.getLogger(PuestoBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SystemException ex) {
                Logger.getLogger(PuestoBean.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }
    
    private Boolean is_en_uso(Puesto puesto){
        try {
            this.query = this.em.createQuery("SELECT e FROM Empleado e WHERE e.baja = false "
                    + "AND e.idPuesto = :idPuesto", Empleado.class);
            this.query.setParameter("idPuesto", puesto);  
            return (this.query.getResultList().size() > 0);
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }
        
        return false;
    }
}
