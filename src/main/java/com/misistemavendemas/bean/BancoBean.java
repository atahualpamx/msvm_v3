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
import com.misistemavendemas.entities.Banco;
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
@Named("bancoBean")
public class BancoBean implements Serializable {
    private static final Logger LOG = Logger.getLogger(BancoBean.class.getCanonicalName());
    @PersistenceContext(unitName = "amx-corePU")
    private EntityManager em;
    @Resource
    private UserTransaction uTx;
    ResourceBundle bundle;
    private Query query = null;
    private Empresa empresa;
    private Banco banco;
    private List<Banco> lstBanco;

    public Empresa getEmpresa() {
        return empresa;
    }

    public void setEmpresa(Empresa empresa) {
        this.empresa = empresa;
    }

    public Banco getBanco() {
        return banco;
    }

    public void setBanco(Banco banco) {
        this.banco = banco;
    }

    public List<Banco> getLstBanco() {
        return lstBanco;
    }

    public void setLstBanco(List<Banco> lstBanco) {
        this.lstBanco = lstBanco;
    }

    public BancoBean() {
        banco = new Banco();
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
//            cargarBancos();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void cargarBancos() {
        try {
            //this.query = this.em.createQuery("SELECT p FROM Banco p WHERE p.baja = false AND p.idEmpresa = :idEmpresa ORDER BY p.nombre");
            this.query = this.em.createQuery("SELECT p FROM Banco p WHERE p.baja = false "
                    + "ORDER BY p.nombre", Banco.class);
            this.query.setParameter("idEmpresa", this.empresa);
            this.lstBanco = new ArrayList<>();
            this.lstBanco = this.query.getResultList();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public List<Banco> cargarBancoes() {
        try {
            //this.query = this.em.createQuery("SELECT p FROM Banco p WHERE p.baja = false AND p.idEmpresa = :idEmpresa ORDER BY p.nombre");
            this.query = this.em.createQuery("SELECT p FROM Banco p WHERE p.baja = false "
                    + "ORDER BY p.nombre", Banco.class);
//            this.query.setParameter("idEmpresa", this.empresa);
            return this.query.getResultList();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }

        return null;
    }

    public void guardar() {
        if (this.banco.getIdBanco() == null) {
            crear();
        } else {
            actualizar();
        }
    }

    public void nuevo_banco() {
        this.banco = new Banco();
        this.banco.setIdEmpresa(this.empresa);
    }

    public void editar_banco(Banco banco) {
        this.banco = banco;
    }

    public void borrar_banco(Banco banco) {
        try {
            uTx.begin();
            banco.setBaja(Boolean.TRUE);
            this.em.merge(banco);
            uTx.commit();
            cargarBancos();
            FacesUtil.addSuccessMessage(null, bundle.getString("registro_baja"), "");
        } catch (Exception ee) {
            try {
                uTx.rollback();
            } catch (IllegalStateException ex) {
                Logger.getLogger(BancoBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SecurityException ex) {
                Logger.getLogger(BancoBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SystemException ex) {
                Logger.getLogger(BancoBean.class.getName()).log(Level.SEVERE, null, ex);
            }
            LOG.log(Level.SEVERE, null, ee);
        }
    }

    private void crear() {
        try {
            uTx.begin();
            if (!is_existe(this.banco)) {
                this.banco.setBaja(Boolean.FALSE);
                this.em.persist(this.banco);
                this.em.flush();
                uTx.commit();
            }

            FacesUtil.addSuccessMessage(null, this.bundle.getString("registro_satisfactorio"), "");
        } catch (Exception ee) {
            try {
                uTx.rollback();
            } catch (IllegalStateException ex) {
                Logger.getLogger(BancoBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SecurityException ex) {
                Logger.getLogger(BancoBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SystemException ex) {
                Logger.getLogger(BancoBean.class.getName()).log(Level.SEVERE, null, ex);
            }
            LOG.log(Level.SEVERE, null, ee);
        }
    }

    private void actualizar() {
        try {
            if (!is_existe(this.banco)) {
                uTx.begin();
                this.em.merge(this.banco);
                uTx.commit();
            }

            FacesUtil.addSuccessMessage(null, bundle.getString("actualizacion_satisfactoria"), "");
        } catch (Exception ee) {
            try {
                uTx.rollback();
            } catch (IllegalStateException ex) {
                Logger.getLogger(BancoBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SecurityException ex) {
                Logger.getLogger(BancoBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SystemException ex) {
                Logger.getLogger(BancoBean.class.getName()).log(Level.SEVERE, null, ex);
            }
            LOG.log(Level.SEVERE, null, ee);
        }
    }

    private Boolean is_existe(Banco banco) {
        try {
            this.query = this.em.createQuery("SELECT e FROM Banco e WHERE e.baja = false "
                    + "AND e.nombre = :nombre", Banco.class);
            this.query.setParameter("nombre", banco.getNombre().trim());
            return (this.query.getResultList().size() > 0);
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }

        return false;
    }
}
