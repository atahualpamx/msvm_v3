/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package com.misistemavendemas.bean;

import com.misistemavendemas.entities.Cliente;
import com.misistemavendemas.entities.Empresa;
import com.misistemavendemas.entities.Persona;
import com.misistemavendemas.entities.Usuario;
import com.misistemavendemas.util.FacesUtil;
import com.misistemavendemas.util.MyUtil;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.ResourceBundle;
import java.util.logging.Level;
import java.util.logging.Logger;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import jakarta.inject.Named;
import jakarta.faces.view.ViewScoped;
import jakarta.faces.context.ExternalContext;
import jakarta.faces.context.FacesContext;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import jakarta.servlet.http.HttpSession;
import jakarta.transaction.SystemException;
import jakarta.transaction.UserTransaction;
import org.primefaces.PrimeFaces;

/**
 *
 * @author AtahualpaMx
 */
@ViewScoped
@Named("clienteBean")
public class ClienteBean implements Serializable{
    @PersistenceContext(unitName = "amx-corePU")
    private EntityManager em;
    @Resource
    private UserTransaction uTx;
    @Inject private PersonaBean personaBean;
    @Inject private ConfiguracionBean configuracionBean;
    
    ResourceBundle bundleMessage;
    ResourceBundle bundleLabel;
    private static final Logger LOG = Logger.getLogger(ClienteBean.class.getCanonicalName());
    private Query query = null;
    private Empresa empresa;
    private Usuario usuario;
    private Cliente cliente;
    private Persona persona;
    private List<Cliente> lstCliente;

    public Persona getPersona() {
        return persona;
    }

    public void setPersona(Persona persona) {
        this.persona = persona;
    }

    public Empresa getEmpresa() {
        return empresa;
    }
    
    public void setEmpresa(Empresa empresa) {
        this.empresa = empresa;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public void setUsuario(Usuario usuario) {
        this.usuario = usuario;
    }

    public Cliente getCliente() {
        return cliente;
    }

    public void setCliente(Cliente cliente) {
        this.cliente = cliente;
    }

    public List<Cliente> getLstCliente() {
        return lstCliente;
    }

    public void setLstCliente(List<Cliente> lstCliente) {
        this.lstCliente = lstCliente;
    }
    
    public ClienteBean(){
        
    }
    
    @PostConstruct
    public void init(){
        try {
            /* Se carga usuario desde la sesión */
            FacesContext fc = FacesContext.getCurrentInstance();
            ExternalContext ec = fc.getExternalContext();
            ec.getSession(true);
            ec.getFlash().setKeepMessages(true);
            this.bundleMessage = ResourceBundle.getBundle("mensaje", fc.getViewRoot().getLocale());
            this.bundleLabel = ResourceBundle.getBundle("etiqueta", fc.getViewRoot().getLocale());
            HttpSession session = (HttpSession) ec.getSession(false);
            usuario = (Usuario) session.getAttribute("amxUsr");
            if (usuario != null) {
                this.empresa = usuario.getIdEmpresa();
            }
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }
    
    public List<Cliente> cargar_clientes(Empresa empresa){
        List<Cliente> lstClientes = new ArrayList<>();
        try {
            this.query = this.em.createQuery("SELECT c FROM Cliente c WHERE c.baja = false AND c.idEmpresa = :empresa "
                    + "ORDER BY c.idPersona.primerApellido, c.idPersona.segundoApellido, "
                    + "c.idPersona.nombre ", Cliente.class);
            this.query.setParameter("empresa", this.empresa);
            lstClientes = this.query.getResultList();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
        
        return lstClientes;
    }
    
    public void cargar_clientes(){
        try {
            this.lstCliente = new ArrayList<>();
            this.query = this.em.createQuery("SELECT c FROM Cliente c WHERE c.baja = false AND c.idEmpresa = :empresa "
                    + "ORDER BY c.idPersona.primerApellido, c.idPersona.segundoApellido, "
                    + "c.idPersona.nombre ", Cliente.class);
            this.query.setParameter("empresa", this.empresa);
            this.lstCliente = this.query.getResultList();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }
    
    public void nuevo_cliente(){
        try{
            this.cliente = new Cliente();
            this.personaBean.nuevaPersona();
            this.persona = this.personaBean.getPersona();
            this.cliente.setIdEmpresa(this.empresa);
            this.cliente.setFechaRegistro(MyUtil.convertirToDate(configuracionBean.getConfigurationDateTime()));
            this.cliente.setBaja(false);
            PrimeFaces.current().executeScript("PF('popcliente').show();");
        }catch(Exception ee){
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }
    
    public void nuevo_cliente_venta(){
        try{
            this.cliente = new Cliente();
            this.personaBean.nuevaPersonaVenta();
            this.persona = this.personaBean.getPersona();
            this.cliente.setIdPersona(this.persona);
            this.cliente.setIdEmpresa(this.empresa);
            this.cliente.setFechaRegistro(MyUtil.convertirToDate(configuracionBean.getConfigurationDateTime()));
            this.cliente.setBaja(false);
        }catch(Exception ee){
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }
    
    public void editar_cliente(Cliente cliente){
        try{
            this.cliente = cliente;
            this.personaBean.cargarPersona(this.cliente.getIdPersona());
            PrimeFaces.current().executeScript("PF('popcliente').show();");
        }catch(Exception ee){
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }
    
    public void editar_cliente_venta(Cliente cliente){
        try{
            this.cliente = cliente;
            this.personaBean.cargarPersonaVenta(this.cliente.getIdPersona());
            PrimeFaces.current().executeScript("PF('popcliente').show();");
        }catch(Exception ee){
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }
    
    public void borrar_cliente(Cliente cliente){
        try{
            uTx.begin();
            cliente.setBaja(Boolean.TRUE);
            this.em.merge(cliente);
            this.em.flush();
            uTx.commit();
            FacesUtil.addSuccessMessage(null, this.bundleMessage.getString("registro_satisfactorio"), "");
        }catch(Exception ee){
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }
    
    public void guardar(){
        try{
            uTx.begin();
            if(this.cliente.getIdCliente()==null){
                if(this.cliente.getIdPersona().getIdPersona() != null){
                    this.em.persist(this.cliente);
                }else{
                    return;
                }
            }else{
                this.em.merge(this.cliente);
            }
            this.em.flush();
            uTx.commit();
        }catch(Exception ee){
            try {
                uTx.rollback();
            } catch (IllegalStateException | SecurityException | SystemException ex) {
                Logger.getLogger(ClienteBean.class.getName()).log(Level.SEVERE, null, ex);
            }
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }
    
    public void agregar_persona(){
        try {
            PrimeFaces current = PrimeFaces.current();
            if(this.empresa != null){
                this.personaBean.setEmpresa(this.empresa);  
            }else{
                this.personaBean.setEmpresa(new Empresa());
            }
            
            if(this.cliente.getIdPersona().getIdPersona() != null){                
                this.personaBean.cargarPersona(this.cliente.getIdPersona());
            }else{                
                this.cliente.setIdPersona(this.persona);
                this.personaBean.setPersona(new Persona());
            }            
            this.personaBean.setRepresentante(Boolean.FALSE);
            current.executeScript("PF('popcliente').show();");
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }
    }
}
