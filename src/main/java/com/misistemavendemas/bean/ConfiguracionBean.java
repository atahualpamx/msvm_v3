package com.misistemavendemas.bean;

import com.misistemavendemas.clases.countries.Countries;
import com.misistemavendemas.entities.Configuracion;
import java.io.Serializable;
import java.io.UnsupportedEncodingException;
import java.util.logging.Logger;
import jakarta.inject.Named;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import jakarta.faces.context.FacesContext;
import jakarta.faces.event.ValueChangeEvent;
import com.misistemavendemas.entities.Empresa;
import com.misistemavendemas.util.FacesUtil;
import java.util.Date;
import java.util.Properties;
import java.util.ResourceBundle;
import java.util.TimeZone;
import java.util.logging.Level;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.faces.context.ExternalContext;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import jakarta.servlet.http.HttpSession;
import jakarta.transaction.UserTransaction;
import com.misistemavendemas.entities.Usuario;
import com.misistemavendemas.task.TaskSendMail;
import com.misistemavendemas.util.EncryptDecryptUtil;
import com.misistemavendemas.util.MyUtil;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import jakarta.faces.event.AjaxBehaviorEvent;
import org.primefaces.PrimeFaces;

/**
 *
 * @author ATahualpa
 */
@ApplicationScoped
@Named("configuracionBean")
public class ConfiguracionBean implements Serializable {
    @jakarta.inject.Inject
    private com.misistemavendemas.services.BitacoraService bitacoraService;
    @PersistenceContext(unitName = "amx-corePU")
    private EntityManager em;
    @Resource
    private UserTransaction uTx;
    private static final Logger LOG = Logger.getLogger(ConfiguracionBean.class.getCanonicalName());
    private String idioma;
    private String email;
    private boolean navegadorMobil;
    private Query query;
    private static Map<String, Object> lstIdiomas;
    private Entry<String, Object> entry;
    private Configuracion configuracion;
    private Empresa empresa;
    private ResourceBundle bundle;
    private Date fechaLimite;
    private LocalDateTime currentDateTime;
    private LocalDateTime configurationDateTime;
    private Usuario usuario;
    private Countries country;

    public Locale getLocale() {
        return new Locale(this.idioma);
    }
    /** Diferencia de horas por empresa (se llena al cargar/guardar la configuración y al primer uso). */
    private final java.util.concurrent.ConcurrentMap<Integer, Integer> difPorEmpresa = new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * Diferencia de horas de la empresa del usuario en sesión. Este bean es de aplicación (compartido por todas las empresas),
     * por eso NO se usa el campo "configuracion" para esto: se toma la de la empresa del usuario que hace la petición.
     */
    public int getDiferenciaHoras() {
        try {
            jakarta.faces.context.FacesContext fc = jakarta.faces.context.FacesContext.getCurrentInstance();
            if (fc == null) {
                return 0;
            }
            jakarta.servlet.http.HttpSession ses = (jakarta.servlet.http.HttpSession) fc.getExternalContext().getSession(false);
            Usuario u = ses == null ? null : (Usuario) ses.getAttribute("amxUsr");
            if (u == null || u.getIdEmpresa() == null) {
                return 0;
            }
            final Empresa emp = u.getIdEmpresa();
            return difPorEmpresa.computeIfAbsent(emp.getIdEmpresa(), k -> {
                java.util.List<Integer> l = this.em.createQuery("SELECT c.diferenciahoraria FROM Configuracion c WHERE c.idEmpresa = :e", Integer.class)
                        .setParameter("e", emp).setMaxResults(1).getResultList();
                return l.isEmpty() || l.get(0) == null ? 0 : l.get(0);
            });
        } catch (Exception e) {
            LOG.log(Level.WARNING, "No se pudo obtener la diferencia de horas: {0}", e.getMessage());
            return 0;
        }
    }

    /** Hora actual de la tienda del usuario en sesión (siempre fresca; la usan ventas, cortes y el reloj de pantalla). */
    public LocalDateTime getConfigurationDateTime() {
        return com.misistemavendemas.util.TiempoTienda.ahora(getDiferenciaHoras());
    }

    /** Vista previa del reloj en la pantalla de configuración (con la diferencia que se está editando, aún sin guardar). */
    public LocalDateTime getPrevisualizacion() {
        return configurationDateTime;
    }

    public void setConfigurationDateTime(LocalDateTime configurationDateTime) {
        this.configurationDateTime = configurationDateTime;
    }

    public LocalDateTime getCurrentDateTime() {
        return currentDateTime;
    }

    public void setCurrentDateTime(LocalDateTime currentDateTime) {
        this.currentDateTime = currentDateTime;
    }

    public Countries getCountry() {
        return country;
    }

    public void setCountry(Countries country) {
        this.country = country;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public void setUsuario(Usuario usuario) {
        this.usuario = usuario;
    }
    
    public boolean isNavegadorMobil() {
        return navegadorMobil;
    }

    public void setNavegadorMobil(boolean navegadorMobil) {
        this.navegadorMobil = navegadorMobil;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public Date getFechaLimite() {
        return fechaLimite;
    }

    public void setFechaLimite(Date fechaLimite) {
        this.fechaLimite = fechaLimite;
    }
    
    public Empresa getEmpresa() {
        return empresa;
    }

    public void setEmpresa(Empresa empresa) {
        this.empresa = empresa;
    }
    
    public Configuracion getConfiguracion() {
        return configuracion;
    }

    public void setConfiguracion(Configuracion configuracion) {
        this.configuracion = configuracion;
    }

    public String getIdioma() {
        return idioma;
    }

    public void setIdioma(String idioma) {
        this.idioma = idioma;
    }

    public Entry<String, Object> getEntry() {
        return entry;
    }

    public void setEntry(Entry<String, Object> entry) {
        this.entry = entry;
    }
    
    public Map<String, Object> getLstIdiomas() {
        return lstIdiomas;
    }

    public static void setLstIdiomas(Map<String, Object> lstIdiomas) {
        ConfiguracionBean.lstIdiomas = lstIdiomas;
    }

    public ConfiguracionBean() {
        FacesContext fc = FacesContext.getCurrentInstance();
        this.bundle = ResourceBundle.getBundle("mensaje", fc.getViewRoot().getLocale());
        this.idioma = "es";
        this.fechaLimite = MyUtil.convertirToDate(this.getConfigurationDateTime());
    }
    
    @PostConstruct
    public void init(){
        try {
            this.lstIdiomas = new LinkedHashMap<>();
            //this.lstIdiomas.put("Español", new Locale("es", "MX"));
            this.lstIdiomas.put("Español", "es");
            this.lstIdiomas.put("English", Locale.ENGLISH);
            actualizarLocale(new Locale(this.idioma));
            /* Se carga usuario desde la sesión */
            FacesContext fc = FacesContext.getCurrentInstance();
            ExternalContext ec = fc.getExternalContext();
            ec.getSession(true);
            ec.getFlash().setKeepMessages(true);
            HttpSession session = (HttpSession) ec.getSession(false);
            Usuario usr = (Usuario) session.getAttribute("amxUsr");
            if (usr != null) {
                this.usuario = usr;
                this.empresa = usr.getIdEmpresa();
            }
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }
    
    private void actualizarLocale(Locale newLocale) {
        FacesContext fc = FacesContext.getCurrentInstance();
        if (fc != null && fc.getViewRoot() != null) {
            fc.getViewRoot().setLocale(newLocale);
            this.bundle = ResourceBundle.getBundle("mensaje", newLocale);
        }
    }
    
    public void cargar_configuracion(Empresa empresa){
        try{
            this.query = this.em.createQuery("SELECT c FROM Configuracion c "
                    + "WHERE c.idEmpresa = :idEmpresa", Configuracion.class); 
            this.query.setParameter("idEmpresa", empresa);
            this.configuracion = new Configuracion();
            if(!this.query.getResultList().isEmpty()){
                this.configuracion = (Configuracion) this.query.getSingleResult();
                this.empresa = empresa;
                
                TimeZone.setDefault(TimeZone.getTimeZone("America/Mexico_City"));
                ZoneId mexicoCityZone = ZoneId.of("America/Mexico_City");
                ZonedDateTime currentZonedDateTime = ZonedDateTime.now(mexicoCityZone);
                this.currentDateTime = currentZonedDateTime.toLocalDateTime();
                this.configurationDateTime = currentZonedDateTime.toLocalDateTime().plusHours(this.configuracion.getDiferenciahoraria());
                this.difPorEmpresa.put(empresa.getIdEmpresa(), this.configuracion.getDiferenciahoraria() == null ? 0 : this.configuracion.getDiferenciahoraria());
            }
        }catch(Exception ee){
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }
    
    public void cargar_configuracion_edit(Empresa empresa) {
        try {
            PrimeFaces current = PrimeFaces.current();
            this.query = this.em.createQuery("SELECT c FROM Configuracion c "
                    + "WHERE c.idEmpresa = :idEmpresa", Configuracion.class);
            this.query.setParameter("idEmpresa", empresa);
            if(this.query.getResultList().isEmpty()){
                this.configuracion = new Configuracion();
                this.configuracion.setIdEmpresa(empresa);
            }else{
                this.configuracion = (Configuracion) this.query.getSingleResult();
            }
            current.executeScript("PF('popconfiguracion').show();");
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }
    
    public void idiomaChanged(ValueChangeEvent e) {
        if (e.getNewValue() != null) {
            String newIdiomaValue = e.getNewValue().toString();
            this.idioma = newIdiomaValue;
            actualizarLocale(new Locale(newIdiomaValue));
        }
    }
    
    public void idiomaChanged(AjaxBehaviorEvent event) {
        if (this.idioma != null) {
            Locale newLocale = new Locale(this.idioma);
            FacesContext fc = FacesContext.getCurrentInstance();
            if (fc != null && fc.getViewRoot() != null) {
                fc.getViewRoot().setLocale(newLocale);
                this.bundle = ResourceBundle.getBundle("etiqueta", newLocale);
            }
        }
    }
    
    public void keepSessionAlive(){
        LOG.log(Level.INFO, "Sesión activa...");
    }
    
    public String mostrarImagen(Empresa emp){
        String strLogo = "";
        try {            
            String path_file = ""; //MyUtil.getVariableAmbiente("path_file");
            Path path = Path.of(path_file, String.valueOf(emp.getIdEmpresa()), emp.getLogoArchivo()==null?"":emp.getLogoArchivo());
            String img = EncryptDecryptUtil.encriptar(path.toString());
            strLogo = "/foto?imagepath="+img;
        } catch (Exception ee) {
        }
        return strLogo;
    }
    
    public void guardar_configuracion(){
        try{
            java.util.Map<String, String> antesAud = this.bitacoraService.fotoActual(com.misistemavendemas.entities.Configuracion.class, com.misistemavendemas.auditoria.AuditoriaUtil.id(this.configuracion));
            uTx.begin();
            if(this.configuracion.getIdConfiguracion()==null){
                this.em.persist(this.configuracion);
            }else{
                this.em.merge(this.configuracion);
            }
            this.em.flush();
            uTx.commit();
            if (this.configuracion.getIdEmpresa() != null) {
                this.difPorEmpresa.put(this.configuracion.getIdEmpresa().getIdEmpresa(),
                        this.configuracion.getDiferenciahoraria() == null ? 0 : this.configuracion.getDiferenciahoraria());
            }
            this.bitacoraService.registrarCambio("CONFIGURACION_MODIFICADA", "Configuracion", com.misistemavendemas.auditoria.AuditoriaUtil.id(this.configuracion), antesAud, com.misistemavendemas.auditoria.AuditoriaUtil.foto(this.configuracion));
            FacesUtil.addSuccessMessage(null, bundle.getString("registro_satisfactorio"), "");
            PrimeFaces.current().executeScript("PF('popconfiguracion').hide();");
        }catch(Exception ee){
            LOG.log(Level.SEVERE, ee.getMessage());
            FacesUtil.addSuccessMessage(null, bundle.getString("error_guardar"), "");
        }
    }
    
    public void enviar_correo_prueba() {
        try {
            final String username = this.configuracion.getUsuario();
            final String password = this.configuracion.getPassword();
            Properties props = new Properties();
            props.put("mail.smtp.host", this.configuracion.getMailHost());
            props.put("mail.smtp.port", "" + this.configuracion.getPuerto());
            props.put("mail.smtp.starttls.enable", "true");
            props.put("mail.smtp.ssl.trust", "smtp.gmail.com");
            props.put("mail.smtp.auth", "true");

            InternetAddress fromIntAddress = new InternetAddress(this.configuracion.getDefaultMail());
            try {
                fromIntAddress.setPersonal("Mi Sistema Vende Más");        // Para setFrom para incluir nombre
            } catch (UnsupportedEncodingException e) {
                Logger.getLogger(TaskSendMail.class.getName()).log(Level.SEVERE, null, e);
            }

            InternetAddress[] destinatarios = {new InternetAddress(email)};
            Session mailSession = Session.getInstance(props, new jakarta.mail.Authenticator() {
                protected PasswordAuthentication getPasswordAuthentication() {
                    return new PasswordAuthentication(username, password);
                }
            });
            mailSession.setDebug(false);
            MimeMessage message = new MimeMessage(mailSession);
            message.setFrom(fromIntAddress);
            message.setRecipients(Message.RecipientType.TO, destinatarios);
            message.setSubject("Correo de prueba");
            message.setSentDate(MyUtil.convertirToDate(this.getConfigurationDateTime()));
            message.setContent(this.configuracion.getContenido(), "text/html");   //Texto con formato HTML                
            Transport.send(message);
            FacesUtil.addSuccessMessage(null, "Correo enviado, favor de revisar su bandeja de entrada", "");
        } catch (MessagingException mex) {
            Logger.getLogger(TaskSendMail.class.getName()).log(Level.SEVERE, null, mex);
            FacesUtil.addErrorMessage(null, "Ocurrió un error en la configuración", "");
        } catch (Exception ex) {
            Logger.getLogger(TaskSendMail.class.getName()).log(Level.SEVERE, null, ex);
            FacesUtil.addErrorMessage(null, "Ocurrió un error en la configuración", "");
        }
    }
    
    public void actualizarReloj(){
        this.configurationDateTime = com.misistemavendemas.util.TiempoTienda.ahora(
                this.configuracion.getDiferenciahoraria() == null ? 0 : this.configuracion.getDiferenciahoraria());
    }
}
