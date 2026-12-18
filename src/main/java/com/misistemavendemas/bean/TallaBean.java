/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package com.misistemavendemas.bean;

import com.misistemavendemas.clases.TallaCustom;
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
import com.misistemavendemas.entities.Talla;
import com.misistemavendemas.entities.TipoTalla;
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
@Named("tallaBean")
public class TallaBean implements Serializable {
    private static final Logger LOG = Logger.getLogger(TallaBean.class.getCanonicalName());
    @PersistenceContext(unitName = "amx-corePU")
    private EntityManager em;
    @Resource
    private UserTransaction uTx;
    ResourceBundle bundle;
    private Query query = null;
    private Empresa empresa;
    private Talla talla;
    private List<Talla> lstTalla;

    public Empresa getEmpresa() {
        return empresa;
    }

    public void setEmpresa(Empresa empresa) {
        this.empresa = empresa;
    }

    public Talla getTalla() {
        return talla;
    }

    public void setTalla(Talla talla) {
        this.talla = talla;
    }

    public List<Talla> getLstTalla() {
        return lstTalla;
    }

    public void setLstTalla(List<Talla> lstTalla) {
        this.lstTalla = lstTalla;
    }

    public TallaBean() {
        talla = new Talla();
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
            Usuario usuario = (Usuario) session.getAttribute("amxUsr");
            if (usuario != null) {
                this.empresa = usuario.getIdEmpresa();
            }
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void cargarTallas() {
        try {
            this.query = this.em.createQuery("SELECT p FROM Talla p "
                    + "WHERE p.baja = false ORDER BY p.mex", Talla.class);
            this.lstTalla = new ArrayList<>();
            this.lstTalla = this.query.getResultList();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public List<Talla> cargarTallass() {
        try {
            this.query = this.em.createQuery("SELECT p FROM Talla p WHERE p.baja = false "
                    + "ORDER BY p.mex", Talla.class);
            return this.query.getResultList();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }

        return null;
    }
    
     public List<Talla> cargarTallass(TipoTalla tipoTalla, boolean omitirMediosPuntos) {
        try {
            List<Talla> lstTalla = new ArrayList<>();
            if(omitirMediosPuntos){
                this.query = this.em.createQuery(
                    "SELECT p FROM Talla p WHERE p.baja = false "
                    + "AND p.idTipoTalla = :idTipoTalla "
                    + "AND p.mex NOT LIKE '%.5' ORDER BY p.mex",Talla.class);
            }else{
                this.query = this.em.createQuery("SELECT p FROM Talla p WHERE p.baja = false "
                    + "AND p.idTipoTalla = :idTipoTalla ORDER BY p.mex", Talla.class);
            }    
            this.query.setParameter("idTipoTalla", tipoTalla);
            lstTalla = this.query.getResultList();
            return lstTalla;
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }

        return null;
    }
     
     public List<TallaCustom> cargarTallasCustom(TipoTalla tipoTalla, boolean omitirMediosPuntos) {
        try {
            if(omitirMediosPuntos){
                this.query = this.em.createQuery(
                    "SELECT p FROM Talla p WHERE p.baja = false "
                    + "AND p.idTipoTalla = :idTipoTalla "
                    + "AND p.mex NOT LIKE '%.5' ORDER BY p.mex", Talla.class);
            }else{
                this.query = this.em.createQuery("SELECT p FROM Talla p WHERE p.baja = false "
                    + "AND p.idTipoTalla = :idTipoTalla ORDER BY p.mex", Talla.class);
            }  
            
            this.query.setParameter("idTipoTalla", tipoTalla);
            List<Talla> lstTa = this.query.getResultList();
            List<TallaCustom> lstCustom = new ArrayList<>();
            
            for(Talla ta : lstTa){
                TallaCustom tc = new TallaCustom();
                tc.setTalla(ta);
                tc.setCantidad(null);                
                lstCustom.add(tc);
            }            
            return lstCustom;
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
        return null;
    }

    public void guardar() {
        if (this.talla.getIdTalla() == null) {
            crear();
        } else {
            actualizar();
        }
        PrimeFaces.current().executeScript("PF('poptalla').hide();");
    }

    public void nuevo_talla() {
        try {
            this.talla = new Talla();
            PrimeFaces current = PrimeFaces.current();
            current.executeScript("PF('poptalla').show();");
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }
    }

    public void editar_talla(Talla talla) {
        this.talla = talla;
    }

    public void borrar_talla(Talla talla) {
        try {
            uTx.begin();
            talla.setBaja(Boolean.TRUE);
            this.em.merge(talla);
            uTx.commit();
            cargarTallas();
            FacesUtil.addSuccessMessage(null, this.bundle.getString("registro_baja"), "");
        } catch (Exception ee) {
            try {
                uTx.rollback();
                LOG.log(Level.SEVERE, null, ee);
            } catch (IllegalStateException ex) {
                Logger.getLogger(TallaBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SecurityException ex) {
                Logger.getLogger(TallaBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SystemException ex) {
                Logger.getLogger(TallaBean.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }

    private void crear() {
        try {
            uTx.begin();
            this.talla.setBaja(Boolean.FALSE);
            this.em.persist(this.talla);
            this.em.flush();
            uTx.commit();

            FacesUtil.addSuccessMessage(null, this.bundle.getString("registro_satisfactorio"), "");
        } catch (Exception ee) {
            try {
                uTx.rollback();
                LOG.log(Level.SEVERE, null, ee);
            } catch (IllegalStateException ex) {
                Logger.getLogger(TallaBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SecurityException ex) {
                Logger.getLogger(TallaBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SystemException ex) {
                Logger.getLogger(TallaBean.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }

    private void actualizar() {
        try {
            uTx.begin();
            this.em.merge(this.talla);
            uTx.commit();
            FacesUtil.addSuccessMessage(null, this.bundle.getString("actualizacion_satisfactoria"), "");
        } catch (Exception ee) {
            try {
                uTx.rollback();
                LOG.log(Level.SEVERE, null, ee);
            } catch (IllegalStateException ex) {
                Logger.getLogger(TallaBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SecurityException ex) {
                Logger.getLogger(TallaBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SystemException ex) {
                Logger.getLogger(TallaBean.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }
}
