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
import com.misistemavendemas.entities.FormaPago;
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
@Named("formaPagoBean")
public class FormaPagoBean implements Serializable {
    private static final Logger LOG = Logger.getLogger(FormaPagoBean.class.getCanonicalName());
    @PersistenceContext(unitName = "amx-corePU")
    private EntityManager em;
    @Resource
    private UserTransaction uTx;
    ResourceBundle bundle;
    private Query query = null;
    private Empresa empresa;
    private FormaPago formaPago;
    private List<FormaPago> lstFormaPago;

    public Empresa getEmpresa() {
        return empresa;
    }

    public void setEmpresa(Empresa empresa) {
        this.empresa = empresa;
    }

    public FormaPago getFormaPago() {
        return formaPago;
    }

    public void setFormaPago(FormaPago formaPago) {
        this.formaPago = formaPago;
    }

    public List<FormaPago> getLstFormaPago() {
        return lstFormaPago;
    }

    public void setLstFormaPago(List<FormaPago> lstFormaPago) {
        this.lstFormaPago = lstFormaPago;
    }

    public FormaPagoBean() {
        formaPago = new FormaPago();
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
//            cargarFormaPagos();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void cargarFormaPagos() {
        try {
            this.query = this.em.createQuery("SELECT p FROM FormaPago p WHERE p.baja = false AND p.idEmpresa = :idEmpresa "
                    + "ORDER BY p.descripcion", FormaPago.class);
            this.query.setParameter("idEmpresa", this.empresa);
            this.lstFormaPago = new ArrayList<>();
            this.lstFormaPago = this.query.getResultList();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public List<FormaPago> cargarFormaPagoes() {
        try {
            this.query = this.em.createQuery("SELECT p FROM FormaPago p WHERE p.baja = false ORDER BY p.descripcion", FormaPago.class);
            return this.query.getResultList();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }

        return null;
    }
    
    public List<FormaPago> cargarFormaPagoVentas() {
        try {
            this.query = this.em.createQuery("SELECT p FROM FormaPago p WHERE p.baja = false "
                    + "AND p.aplicaEnVenta = true "
                    + "ORDER BY p.descripcion", FormaPago.class);
            return this.query.getResultList();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }

        return null;
    }

    public void guardar() {
        if (this.formaPago.getIdFormaPago() == null) {
            crear();
        } else {
            actualizar();
        }
    }

    public void nuevo_formaPago() {
        this.formaPago = new FormaPago();
        this.formaPago.setIdEmpresa(this.empresa);
    }

    public void editar_formaPago(FormaPago formaPago) {
        this.formaPago = formaPago;
    }

    public void borrar_formaPago(FormaPago formaPago) {
        try {
            uTx.begin();
            formaPago.setBaja(Boolean.TRUE);
            this.em.merge(formaPago);
            uTx.commit();
            cargarFormaPagos();
            FacesUtil.addSuccessMessage(null, bundle.getString("registro_baja"), "");
        } catch (Exception ee) {
            try {
                uTx.rollback();
                LOG.log(Level.SEVERE, null, ee);
            } catch (IllegalStateException ex) {
                Logger.getLogger(FormaPagoBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SecurityException ex) {
                Logger.getLogger(FormaPagoBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SystemException ex) {
                Logger.getLogger(FormaPagoBean.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }

    private void crear() {
        try {
            uTx.begin();
            if (!is_existe(this.formaPago)) {
                this.formaPago.setBaja(Boolean.FALSE);
                this.em.persist(this.formaPago);
                this.em.flush();
                uTx.commit();
            }

            FacesUtil.addSuccessMessage(null, this.bundle.getString("registro_satisfactorio"), "");
        } catch (Exception ee) {
            try {
                uTx.rollback();
                LOG.log(Level.SEVERE, null, ee);
            } catch (IllegalStateException ex) {
                Logger.getLogger(FormaPagoBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SecurityException ex) {
                Logger.getLogger(FormaPagoBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SystemException ex) {
                Logger.getLogger(FormaPagoBean.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }

    private void actualizar() {
        try {
            uTx.begin();
            if (!is_existe(this.formaPago)) {
                this.em.merge(this.formaPago);
                uTx.commit();
            }

            FacesUtil.addSuccessMessage(null, bundle.getString("actualizacion_satisfactoria"), "");
        } catch (Exception ee) {
            try {
                uTx.rollback();
                LOG.log(Level.SEVERE, null, ee);
            } catch (IllegalStateException ex) {
                Logger.getLogger(FormaPagoBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SecurityException ex) {
                Logger.getLogger(FormaPagoBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SystemException ex) {
                Logger.getLogger(FormaPagoBean.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }

    private Boolean is_existe(FormaPago formaPago) {
        try {
            this.query = this.em.createQuery("SELECT e FROM FormaPago e WHERE e.baja = false "
                    + "AND e.descripcion = :nombre AND e.idEmpresa = :idEmpresa", FormaPago.class);
            this.query.setParameter("nombre", formaPago.getDescripcion().trim());
            this.query.setParameter("idEmpresa", this.empresa);
            return (this.query.getResultList().size() > 0);
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }

        return false;
    }
}
