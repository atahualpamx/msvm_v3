package com.misistemavendemas.bean;

import com.google.gson.Gson;
import com.misistemavendemas.clases.dipomex.CodigoPostal;
import com.misistemavendemas.clases.dipomex.Dipomex;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import jakarta.annotation.PostConstruct;
import jakarta.inject.Named;
import jakarta.faces.view.ViewScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.NoResultException;
import jakarta.persistence.Query;
import com.misistemavendemas.entities.Ciudad;
import com.misistemavendemas.entities.Contacto;
import com.misistemavendemas.entities.Empresa;
import com.misistemavendemas.entities.Estado;
import com.misistemavendemas.entities.Pais;
import com.misistemavendemas.entities.Persona;
import com.misistemavendemas.entities.Proveedor;
import com.misistemavendemas.util.FacesUtil;
import java.io.IOException;
import java.util.ResourceBundle;
import jakarta.faces.context.FacesContext;
import com.misistemavendemas.entities.Tienda;
import com.misistemavendemas.util.MyUtil;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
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
@Named("contactoBean")
public class ContactoBean implements Serializable {

    private static final Logger LOG = Logger.getLogger(ContactoBean.class.getCanonicalName());
    @PersistenceContext(unitName = "amx-corePU")
    private EntityManager em;
    @Resource
    private UserTransaction uTx;
    ResourceBundle bundle;
    private Query query = null;

    private Proveedor proveedor;
    private Empresa empresa;
    private Persona persona;
    private Pais pais;
    private Estado estado;
    private Ciudad ciudad;
    private Contacto contacto;
    private CodigoPostal codigoPostal;

    private boolean mostrarChecks;

    private List<Pais> lstPais;
    private List<Estado> lstEstado;
    private List<Ciudad> lstCiudad;
    
    private ResourceBundle labelProp;

    public CodigoPostal getCodigoPostal() {
        return codigoPostal;
    }

    public void setCodigoPostal(CodigoPostal codigoPostal) {
        this.codigoPostal = codigoPostal;
    }

    public boolean isMostrarChecks() {
        return mostrarChecks;
    }

    public void setMostrarChecks(boolean mostrarChecks) {
        this.mostrarChecks = mostrarChecks;
    }
    
    public Proveedor getProveedor() {
        return proveedor;
    }

    public void setProveedor(Proveedor proveedor) {
        this.proveedor = proveedor;
    }

    public Empresa getEmpresa() {
        return empresa;
    }

    public void setEmpresa(Empresa empresa) {
        this.empresa = empresa;
    }

    public Persona getPersona() {
        return persona;
    }

    public void setPersona(Persona persona) {
        this.persona = persona;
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

    public Contacto getContacto() {
        return contacto;
    }

    public void setContacto(Contacto contacto) {
        this.contacto = contacto;
    }

    public ContactoBean() {
        contacto = new Contacto();
    }

    @PostConstruct
    void init() {
        cargarCatalogoPais();
        FacesContext fc = FacesContext.getCurrentInstance();
        this.bundle = ResourceBundle.getBundle("mensaje", fc.getViewRoot().getLocale());
        this.labelProp = ResourceBundle.getBundle("etiqueta", fc.getViewRoot().getLocale());
    }

    private void asignarPaisEstados() {
        this.estado = this.contacto.getIdCiudad().getIdEstado();
        this.pais = this.estado.getIdPais();
        cambioPais();
        cambioEstado();

    }

    public void cargarContactoExistente(Empresa empresa) {
        try {
            this.query = this.em.createQuery("SELECT c FROM Contacto c WHERE c.baja=false "
                    + "AND c.idEmpresa = :idEmpresa", Contacto.class);
            this.query.setParameter("idEmpresa", empresa);
            if (!this.query.getResultList().isEmpty()) {
                this.contacto = (Contacto) this.query.getSingleResult();
                asignarPaisEstados();
            }
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }
    }

    public void cargarContactoExistente(Proveedor proveedor) {
        try {
            this.query = this.em.createQuery("SELECT c FROM Contacto c WHERE c.baja=false "
                    + "AND c.idProveedor = :idProveedor", Contacto.class);
            this.query.setParameter("idProveedor", proveedor);
            if (!this.query.getResultList().isEmpty()) {
                this.contacto = (Contacto) this.query.getSingleResult();
                asignarPaisEstados();
            }
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }
    }
    
    public void cargarContactoExistente(Tienda tienda) {
        try {
            this.query = this.em.createQuery("SELECT c FROM Contacto c WHERE c.baja=false "
                    + "AND c.idTienda = :idTienda", Contacto.class);
            this.query.setParameter("idTienda", tienda);
            if (!this.query.getResultList().isEmpty()) {
                this.contacto = (Contacto) this.query.getSingleResult();
                asignarPaisEstados();
            }
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }
    }

    public void cargarContactoExistente(Persona persona) {
        try {
            this.query = this.em.createQuery("SELECT c FROM Contacto c WHERE c.baja=false "
                    + "AND c.idPersona = :idPersona", Contacto.class);
            this.query.setParameter("idPersona", persona);
            if(!this.query.getResultList().isEmpty()){
                this.contacto = (Contacto) this.query.getSingleResult();
                asignarPaisEstados();
            }
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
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
        if (this.contacto.getIdContacto() == null) {
            crear();
        } else {
            actualizar();
        }
        PrimeFaces.current().executeScript("PF('popcontacto').hide()");
    }

    private void crear() {
        try {
            uTx.begin();
            this.em.persist(this.contacto);
            this.em.flush();
            uTx.commit();
            FacesUtil.addSuccessMessage(null, bundle.getString("registro_satisfactorio"), "");
        } catch (Exception ee) {
            try {
                uTx.rollback();
            } catch (IllegalStateException ex) {
                Logger.getLogger(ContactoBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SecurityException ex) {
                Logger.getLogger(ContactoBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SystemException ex) {
                Logger.getLogger(ContactoBean.class.getName()).log(Level.SEVERE, null, ex);
            }
            LOG.log(Level.SEVERE, null, ee);
        }
    }

    private void actualizar() {
        try {
            uTx.begin();
            this.em.merge(this.contacto);
            uTx.commit();
            FacesUtil.addSuccessMessage(null, bundle.getString("actualizacion_satisfactoria"), "");
        } catch (Exception ee) {
            try {
                uTx.rollback();
                LOG.log(Level.SEVERE, null, ee);
            } catch (IllegalStateException ex) {
                Logger.getLogger(ContactoBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SecurityException ex) {
                Logger.getLogger(ContactoBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SystemException ex) {
                Logger.getLogger(ContactoBean.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }

    private String generarContacto(Contacto cont) throws IOException {
        String contacto = "";
        try { 
           StringBuilder builder = new StringBuilder();
            builder.append("<b>").append(labelProp.getString("calle")).append("</b>: ").append(com.misistemavendemas.util.HtmlUtil.escapeHtml(cont.getCalle() == null ? "" : cont.getCalle())).append("<br/>");
            builder.append("<b>").append(labelProp.getString("no_ext")).append("</b>: ").append(com.misistemavendemas.util.HtmlUtil.escapeHtml(cont.getNumeroExterior()==null?"":cont.getNumeroExterior())).append(" ");
            builder.append("<b>").append(labelProp.getString("no_int")).append("</b>: ").append(com.misistemavendemas.util.HtmlUtil.escapeHtml(cont.getNumeroInterior()==null?"":cont.getNumeroInterior())).append("<br/>");
            builder.append("<b>").append(labelProp.getString("colonia")).append("</b>: ").append(com.misistemavendemas.util.HtmlUtil.escapeHtml(cont.getColonia()==null?"":cont.getColonia())).append("<br/>");
            builder.append("<b>").append(labelProp.getString("c_p")).append("</b>: ").append(com.misistemavendemas.util.HtmlUtil.escapeHtml(cont.getCodigoPostal()==null?"":cont.getCodigoPostal())).append("<br/>");
            builder.append("<b>").append(labelProp.getString("ciudad")).append("</b>: ").append(com.misistemavendemas.util.HtmlUtil.escapeHtml(cont.getIdCiudad().getNombre())).append(", ");
            builder.append("<b>").append(labelProp.getString("estado")).append("</b>: ").append(com.misistemavendemas.util.HtmlUtil.escapeHtml(cont.getIdCiudad().getIdEstado().getNombre())).append(", ");
            builder.append("<b>").append(labelProp.getString("pais")).append("</b>: ").append(com.misistemavendemas.util.HtmlUtil.escapeHtml(cont.getIdCiudad().getIdEstado().getIdPais().getNombre())).append("<br/>");
            builder.append("<b>").append(labelProp.getString("tel_of")).append("</b>: ").append(com.misistemavendemas.util.HtmlUtil.escapeHtml(cont.getTelefonoOficina()==null?"":cont.getTelefonoOficina())).append("<br/>");
            builder.append("<b>").append(labelProp.getString("tel_mov")).append("</b>: ").append(com.misistemavendemas.util.HtmlUtil.escapeHtml(cont.getTelefonoMovil()==null?"":cont.getTelefonoMovil())).append("<br/>");
            builder.append("<b>").append(labelProp.getString("email")).append("</b>: ").append(com.misistemavendemas.util.HtmlUtil.escapeHtml(cont.getCorreoElectronico()==null?"":cont.getCorreoElectronico())).append("<br/>");
            builder.append("<b>").append("URL").append("</b>: ").append(com.misistemavendemas.util.HtmlUtil.escapeHtml(cont.getUrl()==null?"":cont.getUrl()));

            contacto = builder.toString();
        } catch (Exception nre) {
        }
        return contacto;
    }

    public String obtenerContacto(Empresa emp) {
        String contacto = "";
        Contacto cont = new Contacto();
        try {
            this.query = this.em.createQuery("SELECT c FROM Contacto c "
                    + "WHERE c.idEmpresa=:idEmpresa AND c.baja = false", Contacto.class);
            this.query.setParameter("idEmpresa", emp);
            cont = (Contacto) this.query.getSingleResult();
            contacto = generarContacto(cont);
        } catch (NoResultException nre) {
        } catch (Exception ee) {
        }
        return contacto;
    }

    public String obtenerContacto(Persona per) {
        String contacto = "";
        Contacto cont = new Contacto();
        try {
            this.query = this.em.createQuery("SELECT c FROM Contacto c "
                    + "WHERE c.idPersona=:idPersona AND c.baja = false", Contacto.class);
            this.query.setParameter("idPersona", per);
            cont = (Contacto) this.query.getSingleResult();
            contacto = generarContacto(cont);
        } catch (NoResultException nre) {
        } catch (Exception ee) {
        }
        return contacto;
    }

    public String obtenerContacto(Proveedor pro) {
        String contacto = "";
        Contacto cont = new Contacto();
        try {
            this.query = this.em.createQuery("SELECT c FROM Contacto c WHERE c.idProveedor=:idProveedor "
                    + "AND c.baja = false", Contacto.class);
            this.query.setParameter("idProveedor", pro);
            cont = (Contacto) this.query.getSingleResult();
            contacto = generarContacto(cont);
        } catch (NoResultException nre) {
        } catch (Exception ee) {
//            LOG.log(Level.SEVERE, null, ee);
        }
        return contacto;
    }
    
    public String obtenerContacto(Tienda tienda) {
        String contacto = "";
        Contacto cont = new Contacto();
        try {
            this.query = this.em.createQuery("SELECT c FROM Contacto c "
                    + "WHERE c.idTienda=:idTienda AND c.baja = false", Contacto.class);
            this.query.setParameter("idTienda", tienda);
            cont = (Contacto) this.query.getSingleResult();
            contacto = generarContacto(cont);
        } catch (NoResultException nre) {
        } catch (Exception ee) {
//            LOG.log(Level.SEVERE, null, ee);
        }
        return contacto;
    }

    public void nuevoContacto() {
        try {
            this.contacto = new Contacto();
            this.contacto.setIdEmpresa(this.empresa);
            this.contacto.setIdPersona(this.persona);
            this.contacto.setIdProveedor(this.proveedor);
            this.pais = null;
            this.estado = null;

        } catch (Exception ee) {
        }
    }
    
    public void cpChange(){
        Gson gson = new Gson();
        try {
            HttpClient httpClient = HttpClient.newHttpClient();
            String url = MyUtil.getVariableAmbiente("dipomex_url")+"?cp="+this.contacto.getCodigoPostal();
            String apikey = MyUtil.getVariableAmbiente("dipomex_apikey");
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(new URI(url)) 
                    .header("Content-Type", "application/json")
                    .header("APIKEY", apikey)
                    .GET()
                    .build();
            
            // Envía la solicitud y maneja la respuesta
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            
            // Procesa la respuesta
            if (response.statusCode() == 200) {
                LOG.log(Level.INFO, "Petición enviada, satisfactoriamente a {0}", url);
                String result = response.body();
                Dipomex dmx = gson.fromJson(result, Dipomex.class);
                this.codigoPostal = dmx.getCodigo_postal();
               Estado estado = this.em.createQuery("SELECT e FROM Estado e WHERE e.abrev = :estado", Estado.class)
                        .setParameter("estado", this.codigoPostal.getEstado_abreviatura())
                        .getSingleResult();
                this.estado = estado;
                this.pais = estado.getIdPais();
                this.cambioPais();
                this.cambioEstado();
                Ciudad ciudad = this.em.createQuery("SELECT c FROM Ciudad c WHERE c.idEstado = :estado AND c.nombre LIKE CONCAT('%',:ciudad,'%')", Ciudad.class)
                        .setParameter("estado", estado)
                        .setParameter("ciudad", this.codigoPostal.getMunicipio())
                        .setMaxResults(1)
                        .getSingleResult();
                this.contacto.setIdCiudad(ciudad);
                
            } else {
                LOG.log(Level.SEVERE, "No se pudo conectar al servicio: ");
            }
        } catch (Exception ex) {
            LOG.log(Level.SEVERE, "No se pudo conectar al servicio: ");
        }
    }
}