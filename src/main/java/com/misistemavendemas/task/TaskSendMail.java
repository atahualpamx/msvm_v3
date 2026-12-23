/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package com.misistemavendemas.task;

import java.io.File;
import java.io.InputStream;
import java.io.UnsupportedEncodingException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Date;
import java.util.Properties;
import java.util.Timer;
import java.util.TimerTask;
import java.util.logging.Level;
import java.util.logging.Logger;
import jakarta.activation.DataHandler;
import jakarta.activation.FileDataSource;
import jakarta.faces.context.ExternalContext;
import jakarta.mail.BodyPart;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.Multipart;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeBodyPart;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.internet.MimeMultipart;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import com.misistemavendemas.entities.Configuracion;
import com.misistemavendemas.entities.Venta;
import com.misistemavendemas.util.MyUtil;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

/**
 *
 * @author AtahualpaMx
 */
public class TaskSendMail{
    private final String email;
    private final String asunto;
    private final Venta venta;
    private ExternalContext ec;
    private final EntityManager em;
    
    public TaskSendMail(String email, String asunto, EntityManager em, Venta venta, ExternalContext ec){
        this.email = email;
        this.asunto = asunto;
        this.venta = venta;
        this.em = em;
        this.ec = ec;
        Timer timer = new Timer();
        timer.schedule(new TaskSendMail.EnviarCorreo(), 2000, 2000);
    }
    
    class EnviarCorreo extends TimerTask{
        @Override
        public void run(){
            boolean debug = false;
            Query query = em.createQuery("SELECT c FROM Configuracion c "
                    + "WHERE c.idEmpresa = :idEmpresa", Configuracion.class);
            query.setParameter("idEmpresa", venta.getIdTienda().getIdEmpresa());
            Configuracion mailServer = (Configuracion) query.getSingleResult();
            LocalDateTime ldt = LocalDateTime.now();
                ZoneId zoneId = ZoneId.systemDefault();
                Instant instant = ldt.atZone(zoneId).toInstant();
            if (mailServer != null) {
                try {
                    final String username = mailServer.getUsuario();
                    final String password = mailServer.getPassword();
                    Properties props = new Properties();
                    // Propablemente para gmail se requiera modificar la cuenta apra aceptar less secure applications. 
                    // (La conexión funciona asi con cuenta de gmail pero falla para ceunta de guanajuato.gob.mx - a menos que modifique la seguridad para less secure apps-)
                    props.put("mail.smtp.host", mailServer.getMailHost());
                    props.put("mail.smtp.port", "" + mailServer.getPuerto());
                    props.put("mail.smtp.starttls.enable", "true");
                    props.put("mail.smtp.ssl.trust", "smtp.gmail.com");
                    props.put("mail.smtp.auth", "true");

                    InternetAddress fromIntAddress = new InternetAddress(mailServer.getDefaultMail());
                    try {
                        fromIntAddress.setPersonal(venta.getIdTienda().getIdEmpresa().getRazonSocial()+ " ("+ venta.getIdTienda().getNombre() +")");        // Para setFrom para incluir nombre

                    } catch (UnsupportedEncodingException e) {
                        Logger.getLogger(TaskSendMail.class.getName()).log(Level.SEVERE, null, e);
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
    //                message.setContent(contenido, "text/html");   //Texto con formato HTML
                    // Create the message part
                    BodyPart messageBodyPart = new MimeBodyPart();
                    // Now set the actual message
    //                messageBodyPart.setText(contenido);
                    String contenido = mailServer.getContenido().replace("tienda.nombre", venta.getIdTienda().getIdEmpresa().getRazonSocial());
                    messageBodyPart.setContent(contenido,"text/html");
                    // Create a multipar message
                    Multipart multipart = new MimeMultipart();
                    // Set text message part
                    multipart.addBodyPart(messageBodyPart);
                    // Part two is attachment
                    messageBodyPart = new MimeBodyPart();
                    String filename = generarTicketVenta();
                    jakarta.activation.DataSource source = new FileDataSource(filename);
                    messageBodyPart.setDataHandler(new DataHandler(source));
                    messageBodyPart.setFileName("ticket_".concat(String.valueOf(venta.getConsecutivo()))
                            .concat("_").concat(String.valueOf(venta.getAnio()))
                            .concat(".pdf"));
                    multipart.addBodyPart(messageBodyPart);
                    // Send the complete message parts
                    message.setContent(multipart);

                    Transport.send(message);
                                        
                    /** Se borra el archivo **/
                    File file = new File(filename);
                    if (file.exists()) {
                        file.delete();
                    }
                    this.cancel();
                } catch (MessagingException mex) {
                    Logger.getLogger(TaskSendMail.class.getName()).log(Level.SEVERE, null, mex);
                    this.cancel();
                } catch (Exception ex) {
                    Logger.getLogger(TaskSendMail.class.getName()).log(Level.SEVERE, null, ex);
                    this.cancel();
                }
            } else {
                this.cancel();
            }
        }
    }
    
    public String generarTicketVenta() {
        String path = "";
        try {
            String host = MyUtil.getVariableAmbiente("main_host");
            String port = MyUtil.getVariableAmbiente("jasper_port");
            String url = MyUtil.getVariableAmbiente("path_reporte");
            String nombre_reporte = "&reportUnit=/reportes/ticket&ID_VENTA=" + this.venta.getIdVenta();

            String fileName = "myticket".concat(String.valueOf(this.venta.getIdVenta())).concat(".pdf");
            path = ec.getRealPath("/");
            path = path.concat("/tmp/");
            path = path.concat(fileName);
            url = host + ":" + port + "/" + url + nombre_reporte;
            InputStream in = new URL(url).openStream();
            Files.copy(in, Paths.get(path), StandardCopyOption.REPLACE_EXISTING);
        } catch (Exception e) {
        }
        
        return path;
    }
}
