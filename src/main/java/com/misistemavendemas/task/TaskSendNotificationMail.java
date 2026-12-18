package com.misistemavendemas.task;

import java.io.UnsupportedEncodingException;
import java.util.Date;
import java.util.Properties;
import java.util.Timer;
import java.util.TimerTask;
import java.util.logging.Level;
import java.util.logging.Logger;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeBodyPart;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.internet.MimeMultipart;
import com.misistemavendemas.entities.Configuracion;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

/**
 *
 * @author AtahualpaMx
 */
public class TaskSendNotificationMail{
    private final String email;
    private final String asunto;
    private final String mensaje;
    private final Configuracion configuracion;
    
    public TaskSendNotificationMail(String email, String asunto, Configuracion configuracion, String mensaje){
        this.email = email;
        this.asunto = asunto;
        this.mensaje = mensaje;
        this.configuracion = configuracion;
        Timer timer = new Timer();
        timer.schedule(new TaskSendNotificationMail.EnviarCorreo(), 2000, 2000);
    }
    
    class EnviarCorreo extends TimerTask{
        @Override
        public void run(){
            boolean debug = false;
            if (configuracion != null) {
                LocalDateTime ldt = LocalDateTime.now();
                ZoneId zoneId = ZoneId.systemDefault();
                Instant instant = ldt.atZone(zoneId).toInstant();
                try {
                    final String username = configuracion.getUsuario();
                    final String password = configuracion.getPassword();
                    Properties props = new Properties();
                    // Propablemente para gmail se requiera modificar la cuenta apra aceptar less secure applications. 
                    // (La conexión funciona asi con cuenta de gmail pero falla para ceunta de guanajuato.gob.mx - a menos que modifique la seguridad para less secure apps-)
                    props.put("mail.smtp.host", configuracion.getMailHost());
                    props.put("mail.smtp.port", "" + configuracion.getPuerto());
                    props.put("mail.smtp.starttls.enable", "true");
                    props.put("mail.smtp.ssl.trust", "smtp.gmail.com");
                    props.put("mail.smtp.auth", "true");

                    InternetAddress fromIntAddress = new InternetAddress(configuracion.getDefaultMail());
                    try {
                        fromIntAddress.setPersonal(configuracion.getIdEmpresa().getRazonSocial());        // Para setFrom para incluir nombre

                    } catch (UnsupportedEncodingException e) {
                        Logger.getLogger(TaskSendNotificationMail.class.getName()).log(Level.SEVERE, null, e);
                    }

                    InternetAddress[] destinatarios = {new InternetAddress(email)};
                    Session mailSession = Session.getInstance(props, new jakarta.mail.Authenticator() {
                        protected PasswordAuthentication getPasswordAuthentication() {
                            return new PasswordAuthentication(username, password);
                        }
                    });
                    mailSession.setDebug(debug);
                    MimeMessage message = new MimeMessage(mailSession);
                    message.setFrom(fromIntAddress);
                    message.setRecipients(Message.RecipientType.TO, destinatarios);
                    message.setSubject(asunto);
                    message.setSentDate(Date.from(instant));

                    MimeMultipart multipart = new MimeMultipart();
                    MimeBodyPart htmlPart = new MimeBodyPart();
                    htmlPart.setContent(mensaje, "text/html; charset=utf-8"); 
                    multipart.addBodyPart(htmlPart);
                    message.setContent(multipart);
                    Transport.send(message);                                       
                    
                    this.cancel();
                } catch (MessagingException mex) {
                    Logger.getLogger(TaskSendNotificationMail.class.getName()).log(Level.SEVERE, null, mex);
                    this.cancel();
                } catch (Exception ex) {
                    Logger.getLogger(TaskSendNotificationMail.class.getName()).log(Level.SEVERE, null, ex);
                    this.cancel();
                }
            } else {
                this.cancel();
            }
        }
    }
}
