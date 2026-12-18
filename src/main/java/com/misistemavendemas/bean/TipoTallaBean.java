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
import com.misistemavendemas.entities.TipoTalla;
import com.misistemavendemas.entities.Usuario;
import jakarta.annotation.Resource;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.SystemException;
import jakarta.transaction.UserTransaction;

/**
 *
 * @author ATahualpa
 */
@ViewScoped
@Named("tipoTallaBean")
public class TipoTallaBean implements Serializable {

    private static final Logger LOG = Logger.getLogger(TipoTallaBean.class.getCanonicalName());
    @PersistenceContext(unitName = "amx-corePU")
    private EntityManager em;
    @Resource
    private UserTransaction uTx;
    ResourceBundle bundle;
    private Query query = null;
    private Empresa empresa;
    private TipoTalla tipoTalla;
    private List<TipoTalla> lstTipoTalla;

    public Empresa getEmpresa() {
        return empresa;
    }

    public void setEmpresa(Empresa empresa) {
        this.empresa = empresa;
    }

    public TipoTalla getTipoTalla() {
        return tipoTalla;
    }

    public void setTipoTalla(TipoTalla tipoTalla) {
        this.tipoTalla = tipoTalla;
    }

    public List<TipoTalla> getLstTipoTalla() {
        return lstTipoTalla;
    }

    public void setLstTipoTalla(List<TipoTalla> lstTipoTalla) {
        this.lstTipoTalla = lstTipoTalla;
    }

    public TipoTallaBean() {
        tipoTalla = new TipoTalla();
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
            if (usuario != null) {
                this.empresa = usuario.getIdEmpresa();
            }
//            }
//            cargarTipoTallas();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void cargarTipoTallas() {
        try {
            this.query = this.em.createQuery("SELECT p FROM TipoTalla p WHERE p.baja = false "
                    + "ORDER BY p.descripcion", TipoTalla.class);
            this.lstTipoTalla = new ArrayList<>();
            this.lstTipoTalla = this.query.getResultList();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public List<TipoTalla> cargarTiposTalla() {
        try {
            this.query = this.em.createQuery("SELECT p FROM TipoTalla p WHERE p.baja = false "
                    + "ORDER BY p.descripcion", TipoTalla.class);
            return this.query.getResultList();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }

        return null;
    }

    public void guardar() {
        if (this.tipoTalla.getIdTipoTalla() == null) {
            crear();
        } else {
            actualizar();
        }
    }

    public void nuevo_tipoTalla() {
        this.tipoTalla = new TipoTalla();
        this.tipoTalla.setIdEmpresa(this.empresa);
    }

    public void editar_tipoTalla(TipoTalla tipoTalla) {
        this.tipoTalla = tipoTalla;
    }

    public void borrar_tipoTalla(TipoTalla tipoTalla) {
        try {
            uTx.begin();
            tipoTalla.setBaja(Boolean.TRUE);
            this.em.merge(tipoTalla);
            uTx.commit();
            cargarTipoTallas();
            FacesUtil.addSuccessMessage(null, bundle.getString("registro_baja"), "");
        } catch (Exception ee) {
            try {
                uTx.rollback();
                LOG.log(Level.SEVERE, null, ee);
            } catch (IllegalStateException ex) {
                Logger.getLogger(TipoTallaBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SecurityException ex) {
                Logger.getLogger(TipoTallaBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SystemException ex) {
                Logger.getLogger(TipoTallaBean.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }

    private void crear() {
        try {
            if (!is_existe(this.tipoTalla)) {
                uTx.begin();
                this.tipoTalla.setBaja(Boolean.FALSE);
                this.em.persist(this.tipoTalla);
                this.em.flush();
                uTx.commit();
            }

            FacesUtil.addSuccessMessage(null, this.bundle.getString("registro_satisfactorio"), "");
        } catch (Exception ee) {
            try {
                uTx.rollback();
                LOG.log(Level.SEVERE, null, ee);
            } catch (IllegalStateException ex) {
                Logger.getLogger(TipoTallaBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SecurityException ex) {
                Logger.getLogger(TipoTallaBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SystemException ex) {
                Logger.getLogger(TipoTallaBean.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }

    private void actualizar() {
        try {
            if (!is_existe(this.tipoTalla)) {
                uTx.begin();
                this.em.merge(this.tipoTalla);
                uTx.commit();
            }
            FacesUtil.addSuccessMessage(null, bundle.getString("actualizacion_satisfactoria"), "");
        } catch (Exception ee) {
            try {
                uTx.rollback();
                LOG.log(Level.SEVERE, null, ee);
            } catch (IllegalStateException ex) {
                Logger.getLogger(TipoTallaBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SecurityException ex) {
                Logger.getLogger(TipoTallaBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SystemException ex) {
                Logger.getLogger(TipoTallaBean.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }

    private Boolean is_existe(TipoTalla tipoTalla) {
        try {
            this.query = this.em.createQuery("SELECT e FROM TipoTalla e WHERE e.baja = false "
                    + "AND e.descripcion = :nombre", TipoTalla.class);
            this.query.setParameter("nombre", tipoTalla.getDescripcion().trim());
            return (this.query.getResultList().size() > 0);
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }

        return false;
    }
}
