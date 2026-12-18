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
import com.misistemavendemas.entities.TipoGasto;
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
@Named("tipoGastoBean")
public class TipoGastoBean implements Serializable {
    private static final Logger LOG = Logger.getLogger(TipoGastoBean.class.getCanonicalName());
    @PersistenceContext(unitName = "amx-corePU")
    private EntityManager em;
    @Resource
    private UserTransaction uTx;
    ResourceBundle bundle;
    private Query query = null;
    private Empresa empresa;
    private TipoGasto tipoGasto;
    private List<TipoGasto> lstTipoGasto;
    
    public Empresa getEmpresa() {
        return empresa;
    }

    public void setEmpresa(Empresa empresa) {
        this.empresa = empresa;
    }

    public TipoGasto getTipoGasto() {
        return tipoGasto;
    }

    public void setTipoGasto(TipoGasto tipoGasto) {
        this.tipoGasto = tipoGasto;
    }

    public List<TipoGasto> getLstTipoGasto() {
        return lstTipoGasto;
    }

    public void setLstTipoGasto(List<TipoGasto> lstTipoGasto) {
        this.lstTipoGasto = lstTipoGasto;
    }
    
    public TipoGastoBean() {
        tipoGasto = new TipoGasto();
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
            cargarTipoGastos();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }
    
    public void cargarTipoGastos(){
        try {
            this.query = this.em.createQuery("SELECT p FROM TipoGasto p WHERE p.baja = false AND p.idEmpresa = :idEmpresa "
                    + "ORDER BY p.descripcion", TipoGasto.class);
            this.query.setParameter("idEmpresa", this.empresa);
            this.lstTipoGasto = new ArrayList<>();
            this.lstTipoGasto = this.query.getResultList();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void guardar() {
        if (this.tipoGasto.getIdTipoGasto()== null) {
            crear();
        } else {
            actualizar();
        }
    }
    
    public void nuevo_tipoGasto(){
        this.tipoGasto = new TipoGasto();
        this.tipoGasto.setIdEmpresa(this.empresa);
        this.tipoGasto.setBaja(Boolean.FALSE);
        PrimeFaces current = PrimeFaces.current();
        current.executeScript("PF('poptipoGasto').show();");
    }
    
    public void editar_tipoGasto(TipoGasto tipoGasto){
        this.tipoGasto = tipoGasto;
        PrimeFaces current = PrimeFaces.current();
        current.executeScript("PF('poptipoGasto').show();");
    }
    
    public void borrar_tipoGasto(TipoGasto tipoGasto){
        try {
//            if(is_en_uso(tipoGasto)){
//                FacesUtil.addWarningMessage(null, this.bundle.getString("tipoGasto_warn_baja"), "");
//            }else{
                uTx.begin();
                tipoGasto.setBaja(Boolean.TRUE);
                this.em.merge(tipoGasto);
                uTx.commit();
                cargarTipoGastos();
                FacesUtil.addSuccessMessage(null, this.bundle.getString("registro_baja"), "");
//            }
        } catch (Exception ee) {
            try {
                uTx.rollback();
                LOG.log(Level.SEVERE, null, ee);
            } catch (IllegalStateException ex) {
                Logger.getLogger(TipoGastoBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SecurityException ex) {
                Logger.getLogger(TipoGastoBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SystemException ex) {
                Logger.getLogger(TipoGastoBean.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }

    private void crear() {
        try {
            uTx.begin();
            this.tipoGasto.setBaja(Boolean.FALSE);
            this.em.persist(this.tipoGasto);
            this.em.flush();
            uTx.commit();
            FacesUtil.addSuccessMessage(null, this.bundle.getString("registro_satisfactorio"), "");
        } catch (Exception ee) {
            try {
                uTx.rollback();
                LOG.log(Level.SEVERE, null, ee);
            } catch (IllegalStateException ex) {
                Logger.getLogger(TipoGastoBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SecurityException ex) {
                Logger.getLogger(TipoGastoBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SystemException ex) {
                Logger.getLogger(TipoGastoBean.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }

    private void actualizar() {
        try {
            uTx.begin();
            this.em.merge(this.tipoGasto);
            uTx.commit();
            FacesUtil.addSuccessMessage(null, this.bundle.getString("actualizacion_satisfactoria"), "");
        } catch (Exception ee) {
            try {
                uTx.rollback();
                LOG.log(Level.SEVERE, null, ee);
            } catch (IllegalStateException ex) {
                Logger.getLogger(TipoGastoBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SecurityException ex) {
                Logger.getLogger(TipoGastoBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SystemException ex) {
                Logger.getLogger(TipoGastoBean.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }
    
    private Boolean is_en_uso(TipoGasto tipoGasto){
        try {
            this.query = this.em.createQuery("SELECT e FROM Empleado e WHERE e.baja = false "
                    + "AND e.idTipoGasto = :idTipoGasto", Empleado.class);
            this.query.setParameter("idTipoGasto", tipoGasto);  
            return (this.query.getResultList().size() > 0);
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }
        
        return false;
    }
}
