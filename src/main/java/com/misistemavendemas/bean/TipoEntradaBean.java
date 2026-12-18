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
import com.misistemavendemas.entities.TipoEntrada;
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
@Named("tipoEntradaBean")
public class TipoEntradaBean implements Serializable {

    private static final Logger LOG = Logger.getLogger(TipoEntradaBean.class.getCanonicalName());
    @PersistenceContext(unitName = "amx-corePU")
    private EntityManager em;
    @Resource
    private UserTransaction uTx;
    ResourceBundle bundle;
    private Query query = null;
    private Empresa empresa;
    private TipoEntrada tipoEntrada;
    private List<TipoEntrada> lstTipoEntrada;

    public Empresa getEmpresa() {
        return empresa;
    }

    public void setEmpresa(Empresa empresa) {
        this.empresa = empresa;
    }

    public TipoEntrada getTipoEntrada() {
        return tipoEntrada;
    }

    public void setTipoEntrada(TipoEntrada tipoEntrada) {
        this.tipoEntrada = tipoEntrada;
    }

    public List<TipoEntrada> getLstTipoEntrada() {
        return lstTipoEntrada;
    }

    public void setLstTipoEntrada(List<TipoEntrada> lstTipoEntrada) {
        this.lstTipoEntrada = lstTipoEntrada;
    }

    public TipoEntradaBean() {
        tipoEntrada = new TipoEntrada();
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
//            cargarTipoEntradas();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void cargarTipoEntradas() {
        try {
            this.query = this.em.createQuery("SELECT p FROM TipoEntrada p WHERE p.baja = false "
                    + "ORDER BY p.nombre", TipoEntrada.class);
            this.lstTipoEntrada = new ArrayList<>();
            this.lstTipoEntrada = this.query.getResultList();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public List<TipoEntrada> cargarTipoEntradaes() {
        try {
            this.query = this.em.createQuery("SELECT p FROM TipoEntrada p "
                    + "WHERE p.baja = false ORDER BY p.nombre", TipoEntrada.class);
            return this.query.getResultList();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }

        return null;
    }

    public void guardar() {
        if (this.tipoEntrada.getIdTipoEntrada() == null) {
            crear();
        } else {
            actualizar();
        }
    }

    public void nuevo_tipoEntrada() {
        this.tipoEntrada = new TipoEntrada();
    }

    public void editar_tipoEntrada(TipoEntrada tipoEntrada) {
        this.tipoEntrada = tipoEntrada;
    }

    public TipoEntrada buscarTipoEntrada(String nombre, Empresa emp){
        try{
            this.query = this.em.createQuery("SELECT t FROM TipoEntrada t "
                    + "WHERE t.baja = false AND t.nombre = :nombre "
                    + "AND t.idEmpresa = :idEmpresa ", TipoEntrada.class);
            this.query.setParameter("tipoEntrada", nombre);
            this.query.setParameter("idEmpresa", emp);
            TipoEntrada te = new TipoEntrada();
            te = (TipoEntrada) this.query.setMaxResults(1).getSingleResult();
            return te;
        }catch(Exception ee){
            LOG.log(Level.SEVERE, ee.getMessage(), ee);
        }
        
        return null;
    }
    
    public void borrar_tipoEntrada(TipoEntrada tipoEntrada) {
        try {
            uTx.begin();
            tipoEntrada.setBaja(Boolean.TRUE);
            this.em.merge(tipoEntrada);
            uTx.commit();
            cargarTipoEntradas();
            FacesUtil.addSuccessMessage(null, bundle.getString("registro_baja"), "");
        } catch (Exception ee) {
            try {
                uTx.rollback();
                LOG.log(Level.SEVERE, null, ee);
            } catch (IllegalStateException ex) {
                Logger.getLogger(TipoEntradaBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SecurityException ex) {
                Logger.getLogger(TipoEntradaBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SystemException ex) {
                Logger.getLogger(TipoEntradaBean.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }

    private void crear() {
        try {
            uTx.begin();
            if (!is_existe(this.tipoEntrada)) {
                this.tipoEntrada.setBaja(Boolean.FALSE);
                this.em.persist(this.tipoEntrada);
                this.em.flush();
                uTx.commit();
            }

            FacesUtil.addSuccessMessage(null, this.bundle.getString("registro_satisfactorio"), "");
        } catch (Exception ee) {
            try {
                uTx.rollback();
                LOG.log(Level.SEVERE, null, ee);
            } catch (IllegalStateException ex) {
                Logger.getLogger(TipoEntradaBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SecurityException ex) {
                Logger.getLogger(TipoEntradaBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SystemException ex) {
                Logger.getLogger(TipoEntradaBean.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }

    private void actualizar() {
        try {
            uTx.begin();
            if (!is_existe(this.tipoEntrada)) {
                this.em.merge(this.tipoEntrada);
                uTx.commit();
            }

            FacesUtil.addSuccessMessage(null, bundle.getString("actualizacion_satisfactoria"), "");
        } catch (Exception ee) {
            try {
                uTx.rollback();
                LOG.log(Level.SEVERE, null, ee);
            } catch (IllegalStateException ex) {
                Logger.getLogger(TipoEntradaBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SecurityException ex) {
                Logger.getLogger(TipoEntradaBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SystemException ex) {
                Logger.getLogger(TipoEntradaBean.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }

    private Boolean is_existe(TipoEntrada tipoEntrada) {
        try {
            this.query = this.em.createQuery("SELECT e FROM TipoEntrada e "
                    + "WHERE e.baja = false AND e.nombre = :nombre", TipoEntrada.class);
            this.query.setParameter("nombre", tipoEntrada.getNombre().trim());
            return (this.query.getResultList().size() > 0);
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }

        return false;
    }
}
