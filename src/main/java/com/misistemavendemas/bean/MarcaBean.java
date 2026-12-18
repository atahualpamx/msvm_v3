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
import com.misistemavendemas.entities.Marca;
import com.misistemavendemas.entities.Producto;
import com.misistemavendemas.entities.Proveedor;
import com.misistemavendemas.entities.ProveedorMarca;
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
@Named("marcaBean")
public class MarcaBean implements Serializable {
    private static final Logger LOG = Logger.getLogger(MarcaBean.class.getCanonicalName());
    @PersistenceContext(unitName = "amx-corePU")
    private EntityManager em;
    @Resource
    private UserTransaction uTx;
    ResourceBundle bundle;
    private Query query = null;
    private Empresa empresa;
    private Marca marca;
    private ProveedorMarca proveedorMarca;
    private Proveedor proveedor;
    private List<Marca> lstMarca;
    
    public Empresa getEmpresa() {
        return empresa;
    }

    public void setEmpresa(Empresa empresa) {
        this.empresa = empresa;
    }

    public Marca getMarca() {
        return marca;
    }

    public void setMarca(Marca marca) {
        this.marca = marca;
    }

    public List<Marca> getLstMarca() {
        return lstMarca;
    }

    public void setLstMarca(List<Marca> lstMarca) {
        this.lstMarca = lstMarca;
    }

    public ProveedorMarca getProveedorMarca() {
        return proveedorMarca;
    }

    public void setProveedorMarca(ProveedorMarca proveedorMarca) {
        this.proveedorMarca = proveedorMarca;
    }

    public Proveedor getProveedor() {
        return proveedor;
    }

    public void setProveedor(Proveedor proveedor) {
        this.proveedor = proveedor;
    }
    
    public MarcaBean() {
        marca = new Marca();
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
//            cargarMarcas();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }
    
    public void cargarMarcas(){
        try {
            this.query = this.em.createQuery("SELECT p FROM Marca p WHERE p.baja = false "
                    + "AND p.idEmpresa = :idEmpresa ORDER BY p.nombre", Marca.class);
            this.query.setParameter("idEmpresa", this.empresa);
            this.lstMarca = new ArrayList<>();
            this.lstMarca = this.query.getResultList();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }
    
    public List<Marca> cargarMarcass(){
        try {
            this.query = this.em.createQuery("SELECT p FROM Marca p WHERE p.baja = false AND p.idEmpresa = :idEmpresa "
                    + "ORDER BY p.nombre", Marca.class);
            this.query.setParameter("idEmpresa", this.empresa);
            return this.query.getResultList();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
        
        return null;
    }
    
    public List<Marca> cargarMarcas(Proveedor proveedor){
        try {
            this.query = this.em.createQuery("SELECT p.idMarca FROM ProveedorMarca p WHERE p.baja = false "
                    + "AND p.idProveedor = :idProveedor ORDER BY p.idMarca.nombre", Marca.class);
            this.query.setParameter("idProveedor", proveedor);
            return this.query.getResultList();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
        
        return null;
    }

    public void guardar() {
        if (this.marca.getIdMarca()== null) {
            crear();
        } else {
            actualizar();
        }
        
        PrimeFaces current = PrimeFaces.current();
        current.executeScript("PF('popmarca').hide();");
    }
    
    public void nuevo_marca(){
        try {
            this.marca = new Marca();
            this.marca.setIdEmpresa(this.empresa);
            PrimeFaces current = PrimeFaces.current();
            current.executeScript("PF('popmarca').show();");
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }
    }
    
    public void nuevo_marca(Marca marca){
        try {
            this.marca = marca;
            this.marca.setIdEmpresa(this.empresa);
            PrimeFaces current = PrimeFaces.current();
            current.executeScript("PF('popmarca').show();");
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }
    }
    
    public void editar_marca(Marca marca){
        this.marca = marca;
    }
    
    public void borrar_marca(Marca marca){
        try {
            if(is_en_uso(marca)){
                FacesUtil.addWarningMessage(null, this.bundle.getString("marca_warn_baja"), "");
            }else{
                uTx.begin();
                marca.setBaja(Boolean.TRUE);
                this.em.merge(marca);
                uTx.commit();
                cargarMarcas();
                FacesUtil.addSuccessMessage(null, this.bundle.getString("registro_baja"), "");
            }
        } catch (Exception ee) {
            try {
                uTx.rollback();
                LOG.log(Level.SEVERE, null, ee);
            } catch (IllegalStateException ex) {
                Logger.getLogger(MarcaBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SecurityException ex) {
                Logger.getLogger(MarcaBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SystemException ex) {
                Logger.getLogger(MarcaBean.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }

    private void crear() {
        try {
            if(!is_existe(this.marca)){
                uTx.begin();
                this.marca.setBaja(Boolean.FALSE);
                this.em.persist(this.marca);
                this.em.flush();
                uTx.commit();
            }
            
            if(this.proveedor != null && this.proveedor.getIdProveedor() != null){
                this.proveedorMarca = new ProveedorMarca();
                this.proveedorMarca.setIdProveedor(this.proveedor);
                this.proveedorMarca.setIdMarca(this.marca);
                this.proveedorMarca.setBaja(Boolean.FALSE);
                
                uTx.begin();
                this.em.persist(this.proveedorMarca);
                this.em.flush();
                uTx.commit();
            }
           
            FacesUtil.addSuccessMessage(null, this.bundle.getString("registro_satisfactorio"), "");
        } catch (Exception ee) {
            try {
                uTx.rollback();
                LOG.log(Level.SEVERE, null, ee);
            } catch (IllegalStateException ex) {
                Logger.getLogger(MarcaBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SecurityException ex) {
                Logger.getLogger(MarcaBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SystemException ex) {
                Logger.getLogger(MarcaBean.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }

    private void actualizar() {
        try {
            if(!is_existe(this.marca)){
                uTx.begin();
                this.em.merge(this.marca);
                uTx.commit();
            }
            
            FacesUtil.addSuccessMessage(null, this.bundle.getString("actualizacion_satisfactoria"), "");
        } catch (Exception ee) {
            try {
                uTx.rollback();
                LOG.log(Level.SEVERE, null, ee);
            } catch (IllegalStateException ex) {
                Logger.getLogger(MarcaBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SecurityException ex) {
                Logger.getLogger(MarcaBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SystemException ex) {
                Logger.getLogger(MarcaBean.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }
    
    private Boolean is_en_uso(Marca marca){
        try {
            this.query = this.em.createQuery("SELECT e FROM Producto e WHERE e.baja = false AND e.idMarca = :idMarca", Producto.class);
            this.query.setParameter("idMarca", marca);  
            return (!this.query.getResultList().isEmpty());
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }
        
        return false;
    }
    
    private Boolean is_existe(Marca marca){
        try {
            this.query = this.em.createQuery("SELECT e FROM Marca e WHERE e.baja = false AND e.nombre = :nombre "
                    + "AND e.idEmpresa = :idEmpresa", Marca.class);
            this.query.setParameter("nombre", marca.getNombre().trim());
            this.query.setParameter("idEmpresa", this.empresa);
            if(!this.query.getResultList().isEmpty()){
                this.marca = (Marca) this.query.setMaxResults(1).getSingleResult();
                return true;
            }else{
                return false;
            }
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }
        
        return false;
    }
}