/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package com.misistemavendemas.task;

import com.misistemavendemas.bean.ImpresionBean;
import com.misistemavendemas.clases.AmxPrintConf;
import com.misistemavendemas.entities.CajaCorte;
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
import com.misistemavendemas.entities.Contacto;
import com.misistemavendemas.entities.TiendaDispositivo;
import com.misistemavendemas.util.MyUtil;
import jakarta.activation.DataHandler;
import jakarta.activation.DataSource;
import jakarta.activation.FileDataSource;
import java.text.SimpleDateFormat;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

/**
 *
 * @author AtahualpaMx
 * Esta tarea, envía el resúmen del último cierre de caja, además de un resúmen de los productos vendidos
 */
public final class TaskEnviarResumen{
    private ImpresionBean impresionBean;
    private static final Logger LOG = Logger.getLogger(EnviarCorreo.class.getCanonicalName());
    private final CajaCorte cajaCorte;
    private final TiendaDispositivo tiendaDispositivo;
    private ExternalContext ec;
    private final EntityManager em;
    private String filename_corte = "";
    private String filename_resumen = "";
    
    public TaskEnviarResumen(EntityManager em, CajaCorte cajaCorte, TiendaDispositivo tiendaDispositivo, ExternalContext ec, ImpresionBean impresionBean){
        this.cajaCorte = cajaCorte;
        this.tiendaDispositivo = tiendaDispositivo;
        this.impresionBean = impresionBean;
        this.em = em;
        this.ec = ec;
        this.filename_resumen = generarResumenProductos(cajaCorte);
        this.filename_corte = generarResumenCorte();
        Timer timer = new Timer();
        timer.schedule(new TaskEnviarResumen.EnviarCorreo(), 2000, 2000);
    }
    
    class EnviarCorreo extends TimerTask{
        @Override
        public void run(){
            boolean debug = false;
            
            Query query = em.createQuery("SELECT c FROM Configuracion c "
                    + "WHERE c.idEmpresa = :idEmpresa", Configuracion.class);
            query.setParameter("idEmpresa", cajaCorte.getIdCaja().getIdTienda().getIdEmpresa());
            Configuracion mailServer = (Configuracion) query.getSingleResult();
            
            query = em.createQuery("SELECT c FROM Contacto c WHERE c.baja = false "
                    + "AND c.idEmpresa = :idEmpresa", Contacto.class);
            query.setParameter("idEmpresa", cajaCorte.getIdCaja().getIdTienda().getIdEmpresa());
            Contacto cont = new Contacto();
            cont = (Contacto) query.setMaxResults(1).getSingleResult();
            LocalDateTime ldt = LocalDateTime.now();
                ZoneId zoneId = ZoneId.systemDefault();
                Instant instant = ldt.atZone(zoneId).toInstant();
            String contenido = "<div style=\"font-family: Arial, sans-serif; color: #333; font-size: 14px; line-height: 1.6; max-width: 600px; margin: 0 auto;\">"
                    + "<p>Estimado usuario,</p><p>Le compartimos el <strong>corte de caja "+ cajaCorte.getIdCaja().getNumeroCaja() +"</strong> y el <strong>resumen de venta de productos</strong> "
                    + "correspondiente al día de hoy de la tienda "+ cajaCorte.getIdCaja().getIdTienda().getNombre() +".</p><p>Encontrará la información detallada en el documento adjunto. Si requiere alguna aclaración o información adicional, "
                    + "no dude en comunicarse con nosotros.</p><p style=\"margin-top: 30px;\">Saludos cordiales<br><hr style=\"border: none; border-top: 1px solid #ccc; margin: 40px 0;\">"
                    + "<p style=\"font-size: 8pt; color: #888;\">Este correo contiene información relacionada con operaciones comerciales. Si usted no es el destinatario previsto, por favor elimine este mensaje.</p></div>";
            if (mailServer != null) {
                try {
                    final String username = mailServer.getUsuario();
                    final String password = mailServer.getPassword();
                    Properties props = new Properties();
                    props.put("mail.smtp.host", mailServer.getMailHost());
                    props.put("mail.smtp.port", "" + mailServer.getPuerto());
                    props.put("mail.smtp.starttls.enable", "true");
                    props.put("mail.smtp.ssl.trust", "smtp.gmail.com");
                    props.put("mail.smtp.auth", "true");

                    InternetAddress fromIntAddress = new InternetAddress(mailServer.getDefaultMail());
                    try {
                        fromIntAddress.setPersonal(cajaCorte.getIdCaja().getIdTienda().getIdEmpresa().getRazonSocial()+ " ("+ cajaCorte.getIdCaja().getIdTienda().getNombre() +")");        // Para setFrom para incluir nombre
                    } catch (UnsupportedEncodingException e) {
                        Logger.getLogger(TaskEnviarResumen.class.getName()).log(Level.SEVERE, null, e);
                    }

                    InternetAddress[] destinatarios = {new InternetAddress(cont.getCorreoElectronico())};
                    Session mailSession = Session.getInstance(props, new jakarta.mail.Authenticator() {
                        protected PasswordAuthentication getPasswordAuthentication() {
                            return new PasswordAuthentication(username, password);
                        }
                    });
                    mailSession.setDebug(debug);
                    MimeMessage message = new MimeMessage(mailSession);
                    message.setFrom(fromIntAddress);
                    message.setRecipients(Message.RecipientType.TO, destinatarios);
                    message.setSubject("Resúmen de corte "+cajaCorte.getNumeroCorte()+", Año: "+cajaCorte.getAnio());
                    message.setSentDate(Date.from(instant));
                    // Create the message part
                    BodyPart messageBodyPart = new MimeBodyPart();
                    // Now set the actual message
                    messageBodyPart.setContent(contenido,"text/html");
                    // Create a multipar message
                    Multipart multipart = new MimeMultipart();
                    // Set text message part
                    multipart.addBodyPart(messageBodyPart);
                    // Part two is attachment
                    messageBodyPart = new MimeBodyPart();
                                       

                    addAttachment(multipart, filename_corte, "corte_".concat(String.valueOf(cajaCorte.getNumeroCorte()))
                            .concat("_").concat(String.valueOf(cajaCorte.getAnio()))
                            .concat(".pdf"));
                    addAttachment(multipart, filename_resumen, "resumen_venta_".concat(String.valueOf(cajaCorte.getNumeroCorte()))
                            .concat("_").concat(String.valueOf(cajaCorte.getAnio()))
                            .concat(".pdf"));
                    
//                    /** Se adjunta el archivo de corte **/                    
                    DataSource source = new FileDataSource(filename_corte);
                    messageBodyPart.setDataHandler(new DataHandler(source));
                    messageBodyPart.setFileName("corte_".concat(String.valueOf(cajaCorte.getNumeroCorte()))
                            .concat("_").concat(String.valueOf(cajaCorte.getAnio()))
                            .concat(".pdf"));
                    
                    /** Se adjunta el archivo de resumen de productos **/
                    DataSource source_prod = new FileDataSource(filename_resumen);
                    messageBodyPart.setDataHandler(new DataHandler(source_prod));
                    messageBodyPart.setFileName("resumen_venta_".concat(String.valueOf(cajaCorte.getNumeroCorte()))
                            .concat("_").concat(String.valueOf(cajaCorte.getAnio()))
                            .concat(".pdf"));
                    
                    multipart.addBodyPart(messageBodyPart);
                    // Send the complete message parts
                    message.setContent(multipart);

                    Transport.send(message);
                                        
                    /** Se borra el archivo **/
                    File file = new File(filename_corte);
                    if (file.exists()) {
                        file.delete();
                    }
                    
                    File file_prod = new File(filename_resumen);
                    if (file_prod.exists()) {
                        file_prod.delete();
                    }
                    this.cancel();
                } catch (Exception ex) {
                    File file = new File(filename_corte);
                    if (file.exists()) {
                        file.delete();
                    }
                    
                    File file_prod = new File(filename_resumen);
                    if (file_prod.exists()) {
                        file_prod.delete();
                    }
                    this.cancel();
                }
            } else {
                this.cancel();
            }
        }
    }
    
    public String generarResumenCorte() {
        String path = "";
        try {
            String host = MyUtil.getVariableAmbiente("main_host");
            String port = MyUtil.getVariableAmbiente("jasper_port");
            String url = MyUtil.getVariableAmbiente("path_reporte");
            String nombre_reporte = "&reportUnit=/reportes/reporte_corte&ID_CORTE=" + this.cajaCorte.getIdCajaCorte();

            String fileName = "corte_".concat(String.valueOf(this.cajaCorte.getIdCajaCorte())).concat(".pdf");
            path = ec.getRealPath("/");
            path = path.concat("/tmp/");
            path = path.concat(fileName);
            url = host.concat(":")
                    .concat(port)
                    .concat("/")
                    .concat(url)
                    .concat(nombre_reporte);
            InputStream in = new URL(url).openStream();
            Files.copy(in, Paths.get(path), StandardCopyOption.REPLACE_EXISTING);
            
            AmxPrintConf impr = new AmxPrintConf();
            impr.setComputerId(this.tiendaDispositivo.getComputadoraId());
            impr.setPrinterId(this.tiendaDispositivo.getImpresoraTicketId());
            impr.setFileToPrint(url);
            List<AmxPrintConf> lst = new ArrayList<>();
        lst.add(impr);
        this.impresionBean.setImpresion(lst);
            this.impresionBean.enviar_impresion();
        } catch (Exception e) {
            LOG.log(Level.SEVERE, null, e);
        }
        
        return path;
    }
    
    public String generarResumenProductos(CajaCorte corteCaja) {
        String path = "";
        try { 
            String host = MyUtil.getVariableAmbiente("main_host");
            String port = MyUtil.getVariableAmbiente("jasper_port");
            String url = MyUtil.getVariableAmbiente("path_reporte");
            String nombre_reporte = "&reportUnit=/reportes/reporte_productos_vendidos";
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
            String fechaDe = sdf.format(corteCaja.getFechaInicioCorte());
            String fechaHasta = sdf.format(corteCaja.getFechaTerminoCorte());
            
            nombre_reporte = nombre_reporte.concat("&P_IDTIENDA=").concat(corteCaja.getIdCaja().getIdTienda().getIdTienda().toString());
            nombre_reporte = nombre_reporte.concat("&P_DE=").concat(fechaDe);
            nombre_reporte = nombre_reporte.concat("&P_HASTA=").concat(fechaHasta);
            
            String fileName = "resumen_".concat(String.valueOf(this.cajaCorte.getIdCajaCorte())).concat(".pdf");
            path = ec.getRealPath("/");
            path = path.concat("/tmp/");
            path = path.concat(fileName);
            url = host.concat(":")
                    .concat(port)
                    .concat("/")
                    .concat(url)
                    .concat(nombre_reporte);
            InputStream in = new URL(url).openStream();
            Files.copy(in, Paths.get(path), StandardCopyOption.REPLACE_EXISTING);
        } catch (Exception e) {
            LOG.log(Level.SEVERE, null, e);
        }
        
        return path;
    }
    
    private static void addAttachment(Multipart multipart, String file_source,  String filename) {
        try {
            DataSource source = new FileDataSource(file_source);
            BodyPart messageBodyPart = new MimeBodyPart();
            messageBodyPart.setDataHandler(new DataHandler(source));
            messageBodyPart.setFileName(filename);
            multipart.addBodyPart(messageBodyPart);
        } catch (MessagingException ex) {
            LOG.log(Level.SEVERE, null, ex);
        }
    }
}
