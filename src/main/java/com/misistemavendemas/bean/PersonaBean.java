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
import jakarta.faces.context.FacesContext;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import com.misistemavendemas.entities.Ciudad;
import com.misistemavendemas.entities.Empresa;
import com.misistemavendemas.entities.Estado;
import com.misistemavendemas.entities.Pais;
import com.misistemavendemas.entities.Persona;
import com.misistemavendemas.entities.Sexo;
import com.misistemavendemas.util.FacesUtil;
import java.util.ResourceBundle;
import com.misistemavendemas.entities.Contacto;
import com.misistemavendemas.entities.Usuario;
import java.util.Optional;
import jakarta.annotation.Resource;
import jakarta.faces.context.ExternalContext;
import jakarta.inject.Inject;
import jakarta.persistence.PersistenceContext;
import jakarta.servlet.http.HttpSession;
import jakarta.transaction.SystemException;
import jakarta.transaction.UserTransaction;
import org.primefaces.PrimeFaces;

/**
 *
 * @author ATahualpa
 */
@ViewScoped
@Named("personaBean")
public class PersonaBean implements Serializable {
    @Inject
    private ContactoBean contactoBean;
    private static final Logger LOG = Logger.getLogger(PersonaBean.class.getCanonicalName());
    @PersistenceContext(unitName = "amx-corePU")
    private EntityManager em;
    @Resource
    private UserTransaction uTx;
    ResourceBundle bundle;
    private Query query = null;

    private boolean representante;
    private Empresa empresa;
    private Persona persona;
    private Pais pais;
    private Estado estado;
    private Ciudad ciudad;
    private Contacto contacto;
    private List<Sexo> lstSexo;
    private List<Pais> lstPais;
    private List<Estado> lstEstado;
    private List<Ciudad> lstCiudad;
    
    private String nombreCorreo;
    private String hostCorreo;

    public String getNombreCorreo() {
        return nombreCorreo;
    }

    public void setNombreCorreo(String nombreCorreo) {
        this.nombreCorreo = nombreCorreo;
    }

    public String getHostCorreo() {
        return hostCorreo;
    }

    public void setHostCorreo(String hostCorreo) {
        this.hostCorreo = hostCorreo;
    }
    
    

    public Contacto getContacto() {
        return contacto;
    }

    public void setContacto(Contacto contacto) {
        this.contacto = contacto;
    }

    public Empresa getEmpresa() {
        return empresa;
    }

    public void setEmpresa(Empresa empresa) {
        this.empresa = empresa;
    }

    public boolean isRepresentante() {
        return representante;
    }

    public void setRepresentante(boolean representante) {
        this.representante = representante;
    }

    public Persona getPersona() {
        return persona;
    }

    public void setPersona(Persona persona) {
        this.persona = persona;
    }

    public Pais getPais() {
        return pais;
    }

    public void setPais(Pais pais) {
        this.pais = pais;
    }

    public Estado getEstado() {
        return estado;
    }

    public void setEstado(Estado estado) {
        this.estado = estado;
    }

    public Ciudad getCiudad() {
        return ciudad;
    }

    public void setCiudad(Ciudad ciudad) {
        this.ciudad = ciudad;
    }

    public List<Sexo> getLstSexo() {
        return lstSexo;
    }

    public void setLstSexo(List<Sexo> lstSexo) {
        this.lstSexo = lstSexo;
    }

    public List<Pais> getLstPais() {
        return lstPais;
    }

    public void setLstPais(List<Pais> lstPais) {
        this.lstPais = lstPais;
    }

    public List<Estado> getLstEstado() {
        return lstEstado;
    }

    public void setLstEstado(List<Estado> lstEstado) {
        this.lstEstado = lstEstado;
    }

    public List<Ciudad> getLstCiudad() {
        return lstCiudad;
    }

    public void setLstCiudad(List<Ciudad> lstCiudad) {
        this.lstCiudad = lstCiudad;
    }

    public PersonaBean() {
        persona = new Persona();
    }

    @PostConstruct
    void init() {
        try {
            FacesContext fc = FacesContext.getCurrentInstance();
            ExternalContext ec = fc.getExternalContext();
            ec.getSession(true);
            ec.getFlash().setKeepMessages(true);
            HttpSession session = (HttpSession) ec.getSession(false);
            Usuario usuario = (Usuario) session.getAttribute("amxUsr");
            if (usuario != null) {
                this.empresa = usuario.getIdEmpresa();
            }
            this.bundle = ResourceBundle.getBundle("mensaje", fc.getViewRoot().getLocale());
            cargarCatalogoSexo();
            cargarCatalogoPais();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void cargarPersona(Persona persn) {
        this.persona = persn;

        this.estado = Optional.ofNullable(persn)
                .map(Persona::getIdCiudadNacimiento)
                .map(Ciudad::getIdEstado)
                .orElse(null);

        this.pais = Optional.ofNullable(this.estado)
                .map(Estado::getIdPais)
                .orElse(null);

        if (this.pais != null) {
            cambioPais();
        }

        if (this.estado != null) {
            cambioEstado();
        }
    }
    
    public void cargarPersonaVenta(Persona persona){
        this.persona = persona;
        this.pais = persona.getIdCiudadNacimiento().getIdEstado().getIdPais();
        cambioPais();
        this.estado = persona.getIdCiudadNacimiento().getIdEstado();
        cambioEstado();
        /** Se agrega nuevo contacto **/
        this.query = this.em.createQuery("SELECT c FROM Contacto c "
                + "WHERE c.idPersona = :idPersona", Contacto.class);
        this.query.setParameter("idPersona", persona);
        if(this.query.getResultList().isEmpty()){
            this.contacto = new Contacto();
            this.contacto.setCalle("");
            this.contacto.setNumeroExterior("");
            this.contacto.setColonia("");
            this.contacto.setEsDomicilioFiscal(false);
            this.contacto.setIdPersona(this.persona);
            this.contacto.setBaja(false);
            this.pais = null;
            this.estado = null;
        }else{
            this.contacto = (Contacto) this.query.setMaxResults(1).getSingleResult();
        }
        
    }

    public void cambioPais() {
        try {
            this.query = this.em.createQuery("SELECT e FROM Estado e WHERE e.idPais = :idPais "
                    + "ORDER BY e.nombre", Estado.class);
            this.query.setParameter("idPais", this.pais);
            this.lstEstado = new ArrayList<>();
            this.lstEstado = this.query.getResultList();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void cambioEstado() {
        try {
            this.query = this.em.createQuery("SELECT c FROM Ciudad c WHERE c.idEstado = :idEstado "
                    + "ORDER BY c.nombre", Ciudad.class);
            this.query.setParameter("idEstado", this.estado);
            this.lstCiudad = new ArrayList<>();
            this.lstCiudad = this.query.getResultList();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void guardar() {
        if (this.empresa != null) {
            this.persona.setIdEmpresa(this.empresa);
        }

        this.persona.setSegundoApellido(this.persona.getSegundoApellido() == null ? "" : this.persona.getSegundoApellido());
        if (this.persona.getIdPersona() == null) {
            if (!isExistePersona(this.persona)) {
                crear();
                this.empresa.setIdPersona(this.persona);
            } else {
                FacesUtil.addSuccessMessage(null, this.bundle.getString("registro_satisfactorio"), "");
            }
        } else {
            actualizar();
            this.empresa.setIdPersona(this.persona);
        }

        if (this.representante) {
            try {
                uTx.begin();
                this.em.merge(this.empresa);
                uTx.commit();
            } catch (Exception ee) {
                try {
                    uTx.rollback();
                    LOG.log(Level.SEVERE, null, ee);
                } catch (IllegalStateException ex) {
                    Logger.getLogger(PersonaBean.class.getName()).log(Level.SEVERE, null, ex);
                } catch (SecurityException ex) {
                    Logger.getLogger(PersonaBean.class.getName()).log(Level.SEVERE, null, ex);
                } catch (SystemException ex) {
                    Logger.getLogger(PersonaBean.class.getName()).log(Level.SEVERE, null, ex);
                }
            }
        }
    }
    
    public void guardar_cliente() {
        if (this.empresa != null) {
            this.persona.setIdEmpresa(this.empresa);
        }

        this.persona.setSegundoApellido(this.persona.getSegundoApellido() == null ? "" : this.persona.getSegundoApellido());
        if (this.persona.getIdPersona() == null) {
            if (!isExistePersona(this.persona)) {
                crear();
                this.empresa.setIdPersona(this.persona);
            } else {
                FacesUtil.addSuccessMessage(null, this.bundle.getString("registro_satisfactorio"), "");
            }
        } else {
            actualizar();
            this.empresa.setIdPersona(this.persona);
        }

        if (this.representante) {
            try {
                uTx.begin();
                this.em.merge(this.empresa);
                uTx.commit();
            } catch (Exception ee) {
                try {
                    uTx.rollback();
                    LOG.log(Level.SEVERE, null, ee);
                } catch (IllegalStateException ex) {
                    Logger.getLogger(PersonaBean.class.getName()).log(Level.SEVERE, null, ex);
                } catch (SecurityException ex) {
                    Logger.getLogger(PersonaBean.class.getName()).log(Level.SEVERE, null, ex);
                } catch (SystemException ex) {
                    Logger.getLogger(PersonaBean.class.getName()).log(Level.SEVERE, null, ex);
                }
            }
        }
    }
    
    public void guardar_cliente_venta() {
        if (this.empresa != null) {
            this.persona.setIdEmpresa(this.empresa);
        }

        this.persona.setSegundoApellido(this.persona.getSegundoApellido() == null ? "" : this.persona.getSegundoApellido());
        if (this.persona.getIdPersona() == null) {
            if (!isExistePersona(this.persona)) {
                crear();
                guardar_contacto_venta();
            } else {
                FacesUtil.addSuccessMessage(null, this.bundle.getString("registro_satisfactorio"), "");
            }
        } else {
            actualizar();
            guardar_contacto_venta();
        }
        
    }
    
    private void guardar_contacto_venta(){
        try{
            uTx.begin();
            if(!this.nombreCorreo.trim().equals("") && !this.hostCorreo.trim().equals("")){
                String email = nombreCorreo.trim().toLowerCase() + "@" + hostCorreo.trim().toLowerCase();
                this.contacto.setCorreoElectronico(email);
            }
            
            if(this.contacto.getIdContacto() == null){
                this.contacto.setIdCiudad(this.persona.getIdCiudadNacimiento());
                this.em.persist(this.contacto);
            }else{
                this.contacto.setIdCiudad(this.persona.getIdCiudadNacimiento());
                this.em.merge(this.contacto);
            }            
            this.em.flush();
            uTx.commit();
        }catch(Exception ee){
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void nuevaPersona() {
        this.persona = new Persona();
        this.persona.setIdEmpresa(this.empresa);
        this.pais = null;
        this.estado = null;
    }
    
    public void nuevaPersonaVenta() {
        this.persona = new Persona();
        this.persona.setIdEmpresa(this.empresa);
        
        /** Se agrega nuevo contacto **/
        this.contacto = new Contacto();
        this.contacto.setCalle("");
        this.contacto.setNumeroExterior("");
        this.contacto.setColonia("");
        this.contacto.setEsDomicilioFiscal(false);
        this.contacto.setIdPersona(this.persona);
        this.contacto.setBaja(false);
        this.pais = null;
        this.estado = null;
    }

    public void agregarContacto() {
        try {
            Contacto contacto = new Contacto();
            contacto.setIdPersona(this.persona);
            this.contactoBean.setContacto(contacto);
            this.contactoBean.setMostrarChecks(false);
            this.contactoBean.cargarContactoExistente(this.persona);
            PrimeFaces current = PrimeFaces.current();
            current.executeScript("PF('popcontacto').show();");
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }
    }

    private void crear() {
        try {
            uTx.begin();
            this.persona.setBaja(Boolean.FALSE);
            this.em.persist(this.persona);
            this.em.flush();
            uTx.commit();
            FacesUtil.addSuccessMessage(null, this.bundle.getString("registro_satisfactorio"), "");
        } catch (Exception ee) {
            try {
                uTx.rollback();
                LOG.log(Level.SEVERE, null, ee);
            } catch (IllegalStateException ex) {
                Logger.getLogger(PersonaBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SecurityException ex) {
                Logger.getLogger(PersonaBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SystemException ex) {
                Logger.getLogger(PersonaBean.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }

    private void actualizar() {
        try {
            uTx.begin();
            this.em.merge(this.persona);
            uTx.commit();
            FacesUtil.addSuccessMessage(null, this.bundle.getString("actualizacion_satisfactoria"), "");
        } catch (Exception ee) {
            try {
                uTx.rollback();
                LOG.log(Level.SEVERE, null, ee);
            } catch (IllegalStateException ex) {
                Logger.getLogger(PersonaBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SecurityException ex) {
                Logger.getLogger(PersonaBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SystemException ex) {
                Logger.getLogger(PersonaBean.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }

    private boolean isExistePersona(Persona person) {
        try {
            this.query = this.em.createQuery("SELECT p FROM Persona p WHERE p.primerApellido = :pa AND p.segundoApellido = :sa AND p.nombre = :nombre "
                    + "AND p.fechaNacimiento = :fnacimiento AND p.idEmpresa = :idEmpresa", Persona.class);
            this.query.setParameter("pa", person.getPrimerApellido())
                    .setParameter("sa", person.getSegundoApellido() == null ? "" : person.getSegundoApellido())
                    .setParameter("nombre", person.getNombre())
                    .setParameter("fnacimiento", person.getFechaNacimiento())
                    .setParameter("idEmpresa", person.getIdEmpresa());
            if (this.query.getResultList().size() > 0) {
                this.persona = (Persona) this.query.getSingleResult();
                return true;
            } else {
                return false;
            }
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
            return false;
        }
    }

    private void cargarCatalogoPais() {
        try {
            this.query = this.em.createNamedQuery("Pais.findByBaja", Pais.class);
            this.query.setParameter("baja", Boolean.FALSE);
            this.lstPais = new ArrayList<>();
            this.lstPais = this.query.getResultList();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    private void cargarCatalogoSexo() {
        try {
            this.query = this.em.createNamedQuery("Sexo.findByBaja", Sexo.class);
            this.query.setParameter("baja", Boolean.FALSE);
            this.lstSexo = new ArrayList<>();
            this.lstSexo = this.query.getResultList();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }
}
