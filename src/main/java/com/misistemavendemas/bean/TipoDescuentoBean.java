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
import com.misistemavendemas.entities.TipoDescuento;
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
@Named("tipoDescuentoBean")
public class TipoDescuentoBean implements Serializable {

    private static final Logger LOG = Logger.getLogger(TipoDescuentoBean.class.getCanonicalName());
    @PersistenceContext(unitName = "amx-corePU")
    private EntityManager em;
    @Resource
    private UserTransaction uTx;
    ResourceBundle bundle;
    private Query query = null;
    private Empresa empresa;
    private TipoDescuento tipoDescuento;
    private List<TipoDescuento> lstTipoDescuento;

    public Empresa getEmpresa() {
        return empresa;
    }

    public void setEmpresa(Empresa empresa) {
        this.empresa = empresa;
    }

    public TipoDescuento getTipoDescuento() {
        return tipoDescuento;
    }

    public void setTipoDescuento(TipoDescuento tipoDescuento) {
        this.tipoDescuento = tipoDescuento;
    }

    public List<TipoDescuento> getLstTipoDescuento() {
        return lstTipoDescuento;
    }

    public void setLstTipoDescuento(List<TipoDescuento> lstTipoDescuento) {
        this.lstTipoDescuento = lstTipoDescuento;
    }

    public TipoDescuentoBean() {
        tipoDescuento = new TipoDescuento();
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
//            cargarTipoDescuentos();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void cargarTipoDescuentos() {
        try {
            this.query = this.em.createQuery("SELECT p FROM TipoDescuento p "
                    + "WHERE p.baja = false ORDER BY p.nombre", TipoDescuento.class);
            this.lstTipoDescuento = new ArrayList<>();
            this.lstTipoDescuento = this.query.getResultList();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public List<TipoDescuento> cargarTipoDescuentoes() {
        try {
            this.query = this.em.createQuery("SELECT p FROM TipoDescuento p "
                    + "WHERE p.baja = false ORDER BY p.nombre", TipoDescuento.class);
            return this.query.getResultList();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }

        return null;
    }

    public void guardar() {
        if (this.tipoDescuento.getIdTipoDescuento() == null) {
            crear();
        } else {
            actualizar();
        }
    }

    public void nuevo_tipoDescuento() {
        this.tipoDescuento = new TipoDescuento();
    }

    public void editar_tipoDescuento(TipoDescuento tipoDescuento) {
        this.tipoDescuento = tipoDescuento;
    }

    public void borrar_tipoDescuento(TipoDescuento tipoDescuento) {
        try {
            uTx.begin();
            tipoDescuento.setBaja(Boolean.TRUE);
            this.em.merge(tipoDescuento);
            uTx.commit();
            cargarTipoDescuentos();
            FacesUtil.addSuccessMessage(null, bundle.getString("registro_baja"), "");
        } catch (Exception ee) {
            try {
                uTx.rollback();
                LOG.log(Level.SEVERE, null, ee);
            } catch (IllegalStateException ex) {
                Logger.getLogger(TipoDescuentoBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SecurityException ex) {
                Logger.getLogger(TipoDescuentoBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SystemException ex) {
                Logger.getLogger(TipoDescuentoBean.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }

    private void crear() {
        try {            
            if (!is_existe(this.tipoDescuento)) {
                uTx.begin();
                this.tipoDescuento.setBaja(Boolean.FALSE);
                this.em.persist(this.tipoDescuento);
                this.em.flush();
                uTx.commit();
            }

            FacesUtil.addSuccessMessage(null, this.bundle.getString("registro_satisfactorio"), "");
        } catch (Exception ee) {
            try {
                uTx.rollback();
                LOG.log(Level.SEVERE, null, ee);
            } catch (IllegalStateException ex) {
                Logger.getLogger(TipoDescuentoBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SecurityException ex) {
                Logger.getLogger(TipoDescuentoBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SystemException ex) {
                Logger.getLogger(TipoDescuentoBean.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }

    private void actualizar() {
        try {
            if (!is_existe(this.tipoDescuento)) {
                uTx.begin();
                this.em.merge(this.tipoDescuento);
                uTx.commit();
            }

            FacesUtil.addSuccessMessage(null, bundle.getString("actualizacion_satisfactoria"), "");
        } catch (Exception ee) {
            try {
                uTx.rollback();
                LOG.log(Level.SEVERE, null, ee);
            } catch (IllegalStateException ex) {
                Logger.getLogger(TipoDescuentoBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SecurityException ex) {
                Logger.getLogger(TipoDescuentoBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SystemException ex) {
                Logger.getLogger(TipoDescuentoBean.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }

    private Boolean is_existe(TipoDescuento tipoDescuento) {
        try {
            this.query = this.em.createQuery("SELECT e FROM TipoDescuento e "
                    + "WHERE e.baja = false AND e.nombre = :nombre", TipoDescuento.class);
            this.query.setParameter("nombre", tipoDescuento.getNombre().trim());
            return (this.query.getResultList().size() > 0);
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }

        return false;
    }
}
