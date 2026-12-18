package com.misistemavendemas.bean;

import com.misistemavendemas.datamodel.MensajeContactoLazyDataModel;
import com.misistemavendemas.entities.Configuracion;
import com.misistemavendemas.entities.Empresa;
import com.misistemavendemas.entities.MensajeContacto;
import com.misistemavendemas.entities.Usuario;
import com.misistemavendemas.task.TaskSendMail;
import com.misistemavendemas.util.FacesUtil;
import com.misistemavendemas.util.MyUtil;
import jakarta.inject.Named;
import jakarta.faces.view.ViewScoped;
import java.io.Serializable;
import java.io.UnsupportedEncodingException;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Properties;
import java.util.ResourceBundle;
import java.util.logging.Level;
import java.util.logging.Logger;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import jakarta.faces.context.ExternalContext;
import jakarta.faces.context.FacesContext;
import jakarta.inject.Inject;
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
import org.primefaces.PrimeFaces;
import org.primefaces.model.LazyDataModel;

/**
 *
 * @author AtahualpaCreativo
 */
@Named(value = "mensajeContactoBean")
@ViewScoped
public class MensajeContactoBean implements Serializable {
    @PersistenceContext(unitName = "amx-corePU")
    private EntityManager em;
    @Resource
    private UserTransaction uTx;
    @Inject private ConfiguracionBean configuracionBean;
    private ResourceBundle bundleMessage;
    private ResourceBundle bundleLabel;
    private static final Logger LOG = Logger.getLogger(MensajeContactoBean.class.getCanonicalName());
    private long numMensajes;
    private Date fechaActual;
    private String respuesta;
    private Empresa empresa;
    private Query query;
    private MensajeContacto mensajeContacto;
    private LazyDataModel<MensajeContacto> lstMensajes;
    private List<Date> lstRango;

    public String getRespuesta() {
        return respuesta;
    }

    public void setRespuesta(String respuesta) {
        this.respuesta = respuesta;
    }

    public MensajeContacto getMensajeContacto() {
        return mensajeContacto;
    }

    public void setMensajeContacto(MensajeContacto mensajeContacto) {
        this.mensajeContacto = mensajeContacto;
    }

    public Date getFechaActual() {
        return fechaActual;
    }

    public void setFechaActual(Date fechaActual) {
        this.fechaActual = fechaActual;
    }

    public List<Date> getLstRango() {
        return lstRango;
    }

    public void setLstRango(List<Date> lstRango) {
        this.lstRango = lstRango;
    }

    public LazyDataModel<MensajeContacto> getLstMensajes() {
        return lstMensajes;
    }

    public void setLstMensajes(LazyDataModel<MensajeContacto> lstMensajes) {
        this.lstMensajes = lstMensajes;
    }

    public long getNumMensajes() {
        return numMensajes;
    }

    public void setNumMensajes(long numMensajes) {
        this.numMensajes = numMensajes;
    }

    public MensajeContactoBean() {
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
            Usuario usuario = (Usuario) session.getAttribute("amxUsr");
            if (usuario != null) {
                this.empresa = usuario.getIdEmpresa();
            }
            
            this.fechaActual = MyUtil.convertirToDate(configuracionBean.getConfigurationDateTime());
            Calendar cal = Calendar.getInstance();
            cal.setTime(this.fechaActual);
            cal.add(Calendar.DAY_OF_MONTH, -10);
            this.lstRango = new ArrayList<Date>();
            this.lstRango.add(cal.getTime());
            this.lstRango.add(fechaActual);
            
            this.contarMensajes();
            this.mostrarMensajes();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }
    
    public void contarMensajes(){
       this.query = this.em.createQuery("SELECT COUNT(m) FROM MensajeContacto m "
               + "WHERE m.leido = false AND m.idEmpresa = :idEmpresa", Long.class)
               .setParameter("idEmpresa", this.empresa);
       this.numMensajes = (Long) this.query.getSingleResult();
    }
    
    public void mostrarMensajes(){
        this.lstMensajes = new MensajeContactoLazyDataModel(this.em, this.empresa, this.lstRango.get(0), this.lstRango.get(1));
    }
    
    public void responderMensaje(){
        try {
            String citaRespuesta = "<blockquote cite=\"mailto:"+ this.mensajeContacto.getEmail() +"\"><footer><cite>"+ this.mensajeContacto.getMensaje() +"</cite></footer></blockquote>";
            Configuracion configuracion = this.em.createQuery("SELECT c FROM Configuracion c WHERE c.idEmpresa = :idEmpresa", Configuracion.class)
                    .setParameter("idEmpresa", this.empresa)
                    .setMaxResults(1)
                    .getSingleResult();
            final String username = configuracion.getUsuario();
            final String password = configuracion.getPassword();
            Properties props = new Properties();
            props.put("mail.smtp.host", configuracion.getMailHost());
            props.put("mail.smtp.port", "" + configuracion.getPuerto());
            props.put("mail.smtp.starttls.enable", "true");
            props.put("mail.smtp.ssl.trust", "smtp.gmail.com");
            props.put("mail.smtp.auth", "true");

            InternetAddress fromIntAddress = new InternetAddress(configuracion.getDefaultMail());
            try {
                fromIntAddress.setPersonal(this.empresa.getRazonSocial());        // Para setFrom para incluir nombre
            } catch (UnsupportedEncodingException e) {
                Logger.getLogger(TaskSendMail.class.getName()).log(Level.SEVERE, null, e);
            }

            InternetAddress[] destinatarios = {new InternetAddress(this.mensajeContacto.getEmail())};
            Session mailSession = Session.getInstance(props, new jakarta.mail.Authenticator() {
                protected PasswordAuthentication getPasswordAuthentication() {
                    return new PasswordAuthentication(username, password);
                }
            });
            mailSession.setDebug(false);
            MimeMessage message = new MimeMessage(mailSession);
            message.setFrom(fromIntAddress);
            message.setRecipients(Message.RecipientType.TO, destinatarios);
            message.setSubject(this.bundleLabel.getString("atencion_cliente"));
            message.setSentDate(MyUtil.convertirToDate(configuracionBean.getConfigurationDateTime()));
            message.setContent(citaRespuesta+" "+this.respuesta, "text/html");              
            Transport.send(message);
            this.respuesta = "";
            //this.mensajeContacto = null;
            FacesUtil.addSuccessMessage(null, this.bundleMessage.getString("respuesta_mensaje"), "");
            PrimeFaces.current().executeScript("PF('popmensaje').hide();");
        } catch (MessagingException mex) {
            Logger.getLogger(TaskSendMail.class.getName()).log(Level.SEVERE, null, mex);
            FacesUtil.addErrorMessage(null, "No se pudo mandar el correo", "");
        } catch (Exception ex) {
            Logger.getLogger(TaskSendMail.class.getName()).log(Level.SEVERE, null, ex);
            FacesUtil.addErrorMessage(null, "No se pudo mandar el correo", "");
        }
    }
    
    
    public void leerMensaje(MensajeContacto mensaje){
        if (!mensaje.getLeido()) {
            try {
                mensaje.setLeido(Boolean.TRUE);
                uTx.begin();
                this.em.merge(mensaje);
                this.em.flush();
                uTx.commit();
            } catch (Exception ee) {
            }
        }
        this.mensajeContacto = mensaje;
        PrimeFaces pf = PrimeFaces.current();
        pf.executeScript("PF('popmensaje').show();");
    }
    
    public void marcarMensaje(MensajeContacto mensaje){
        mensaje.setLeido(!mensaje.getLeido());
        try{
            uTx.begin();
            this.em.merge(mensaje);
            this.em.flush();
            uTx.commit();
            this.mostrarMensajes();
        }catch(Exception ee){
            
        }
    }
}
