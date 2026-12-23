package com.misistemavendemas.bean;

import com.misistemavendemas.clases.AmxPrintConf;
import com.misistemavendemas.datamodel.PedidoEnLineaLazyDataModel;
import com.misistemavendemas.entities.Configuracion;
import com.misistemavendemas.entities.Contacto;
import com.misistemavendemas.entities.PedidoEnLineaDetalle;
import com.misistemavendemas.entities.Empresa;
import com.misistemavendemas.entities.EstatusPedido;
import com.misistemavendemas.entities.PedidoEnLinea;
import com.misistemavendemas.entities.Tienda;
import com.misistemavendemas.entities.TiendaDispositivo;
import com.misistemavendemas.entities.Usuario;
import com.misistemavendemas.services.InventarioService;
import com.misistemavendemas.util.TxUtil;
import com.misistemavendemas.task.TaskSendNotificationMail;
import com.misistemavendemas.util.FacesUtil;
import com.misistemavendemas.util.MyUtil;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import jakarta.inject.Named;
import jakarta.faces.view.ViewScoped;
import java.io.Serializable;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;
import java.util.logging.Level;
import java.util.logging.Logger;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import jakarta.faces.context.ExternalContext;
import jakarta.faces.context.FacesContext;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import jakarta.servlet.http.HttpSession;
import jakarta.transaction.UserTransaction;
import org.primefaces.PrimeFaces;
import org.primefaces.model.LazyDataModel;

/**
 *
 * @author UsuarioSG
 */
@Named(value = "pedidosEnLineaBean")
@ViewScoped
public class PedidosEnLineaBean implements Serializable {
    @PersistenceContext(unitName = "amx-corePU")
    private EntityManager em;
    @Resource
    private UserTransaction uTx;
    @Inject private InventarioService inventarioService;
    @Inject private ConfiguracionBean configuracionBean;
    @Inject private ImpresionBean impresionBean;
    @Inject private CotizarEnvioBean cotizarEnvioBean;
    private ResourceBundle bundleMessage;
    private ResourceBundle bundleLabel;
    private static final Logger LOG = Logger.getLogger(PedidosEnLineaBean.class.getCanonicalName());
    private long numPedidos;
    private String tmpFile;
    private String tmpFileToPrint;
    private Date fechaActual;
    private Query query;
    private Empresa empresa;
    private Tienda tienda;    
    private PedidoEnLinea pel;
    private PedidoEnLinea pelCopy;
    private TiendaDispositivo tiendaDispositivo;
    private LazyDataModel<PedidoEnLinea> lstPel;
    private List<PedidoEnLineaDetalle> lstDetalle;
    private List<Date> lstRango;
    private List<EstatusPedido> lstEstatusPedido;

    public TiendaDispositivo getTiendaDispositivo() {
        return tiendaDispositivo;
    }

    public void setTiendaDispositivo(TiendaDispositivo tiendaDispositivo) {
        this.tiendaDispositivo = tiendaDispositivo;
    }

    public String getTmpFile() {
        return tmpFile;
    }

    public void setTmpFile(String tmpFile) {
        this.tmpFile = tmpFile;
    }

    public String getTmpFileToPrint() {
        return tmpFileToPrint;
    }

    public void setTmpFileToPrint(String tmpFileToPrint) {
        this.tmpFileToPrint = tmpFileToPrint;
    }

    public List<EstatusPedido> getLstEstatusPedido() {
        return lstEstatusPedido;
    }

    public void setLstEstatusPedido(List<EstatusPedido> lstEstatusPedido) {
        this.lstEstatusPedido = lstEstatusPedido;
    }

    public List<PedidoEnLineaDetalle> getLstDetalle() {
        return lstDetalle;
    }

    public void setLstDetalle(List<PedidoEnLineaDetalle> lstDetalle) {
        this.lstDetalle = lstDetalle;
    }

    public long getNumPedidos() {
        return numPedidos;
    }

    public void setNumPedidos(long numPedidos) {
        this.numPedidos = numPedidos;
    }
    
    public Date getFechaActual() {
        return fechaActual;
    }

    public void setFechaActual(Date fechaActual) {
        this.fechaActual = fechaActual;
    }    

    public PedidoEnLinea getPel() {
        return pel;
    }

    public void setPel(PedidoEnLinea pel) {
        this.pel = pel;
    }

    public LazyDataModel<PedidoEnLinea> getLstPel() {
        return lstPel;
    }

    public void setLstPel(LazyDataModel<PedidoEnLinea> lstPel) {
        this.lstPel = lstPel;
    }

    public List<Date> getLstRango() {
        return lstRango;
    }

    public void setLstRango(List<Date> lstRango) {
        this.lstRango = lstRango;
    }
    
    
    public PedidosEnLineaBean() {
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
            
            this.contarPedidos();
            this.buscarPedidos();
            
            this.query = this.em.createQuery("SELECT t.idTienda FROM EmpleadoTienda t "
                        + "WHERE t.idEmpleado = :idEmpleado AND t.baja = false", Tienda.class);
                    this.query.setParameter("idEmpleado", usuario.getIdEmpleado());
                    this.tienda = (Tienda) this.query.setMaxResults(1).getSingleResult();
            this.tiendaDispositivo = new TiendaDispositivo();
            this.query = this.em.createQuery("SELECT t FROM TiendaDispositivo t WHERE t.baja = false "
                    + "AND t.idTienda = :idTienda AND t.actual = true", TiendaDispositivo.class);
            this.query.setParameter("idTienda", tienda);
            if(!this.query.getResultList().isEmpty()){
                this.tiendaDispositivo = (TiendaDispositivo) this.query.setMaxResults(1).getSingleResult();
            }else{
                this.tiendaDispositivo.setIdTienda(tienda);
                this.tiendaDispositivo.setBaja(false);
            }
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }
    
    public void contarPedidos(){
       this.query = this.em.createQuery("SELECT COUNT(m) FROM PedidoEnLinea m WHERE m.idEstatusPedido.idEstatusPedido = 1 AND m.idEmpresa = :idEmpresa", Long.class)
               .setParameter("idEmpresa", this.empresa);
       this.numPedidos = (Long) this.query.getSingleResult();
    }
    
    public void buscarPedidos(){
        this.lstPel = new PedidoEnLineaLazyDataModel(this.em, this.empresa, this.lstRango);
    }
    
    public void atenderPedido(PedidoEnLinea pl){
        this.cargarCatalogo();
        this.pel = pl;
        this.pelCopy = new PedidoEnLinea();
        this.pelCopy.setIdEstatusPedido(pl.getIdEstatusPedido());
        this.lstDetalle = this.em.createQuery("SELECT d FROM PedidoEnLineaDetalle d WHERE d.idPedidoEnLinea = :pedido", PedidoEnLineaDetalle.class)
                .setParameter("pedido", pl)
                .getResultList();
        
        PrimeFaces.current().executeScript("PF('poppedido').show();");
    }
    
    public void cancelarPedido(PedidoEnLinea pl){
        try {
            EstatusPedido ep = (EstatusPedido) this.em.createNamedQuery("EstatusPedido.findByNombre")
                    .setParameter("nombre", "CANCELADO")
                    .getSingleResult();
            
            // Si el pedido ya había descontado existencia (estatus 2, pendiente de pago, o posterior), se regresa.
            // Antes esta tarea volvía a RESTAR la existencia al cancelar.
            EstatusPedido previo = pl.getIdEstatusPedido();
            boolean yaDescontado = previo != null && previo.getIdEstatusPedido() != null
                    && previo.getIdEstatusPedido() >= 2 && !"CANCELADO".equalsIgnoreCase(previo.getNombre());
            
            pl.setIdEstatusPedido(ep);
            uTx.begin();
            this.em.merge(pl);
            if (yaDescontado) {
                this.inventarioService.reintegrarPorPedido(pl);
            }
            this.em.flush();
            uTx.commit();
            
            this.buscarPedidos();
        } catch (Exception ex) {
            TxUtil.rollback(uTx);
            Logger.getLogger(PedidosEnLineaBean.class.getName()).log(Level.SEVERE, null, ex);
        }
    }
    
    private void cargarCatalogo(){
        this.lstEstatusPedido = this.em.createQuery("SELECT e FROM EstatusPedido e WHERE e.baja = false AND e.orden IS NOT NULL ORDER BY e.orden", EstatusPedido.class).getResultList();
    }
    
    public void guardarCambiosPedido() {
        try {
            boolean cambioEstatus = !this.pelCopy.getIdEstatusPedido().getIdEstatusPedido().equals(this.pel.getIdEstatusPedido().getIdEstatusPedido());
            uTx.begin();
            this.em.merge(pel);
            //Cuando el estatus pasa a 2, PENDIENTE DE PAGO, se descuenta el producto del almacén (misma transacción).
            if (cambioEstatus && this.pel.getIdEstatusPedido().getIdEstatusPedido() == 2) {
                this.inventarioService.descontarPorPedido(this.pel);
            }
            this.em.flush();
            uTx.commit();
                        
            if(cambioEstatus){
                enviarCorreo(pel);
            }
            
            this.buscarPedidos();
            PrimeFaces.current().executeScript("PF('poppedido').hide();");
        } catch (Exception ex) {
            TxUtil.rollback(uTx);
            LOG.log(Level.SEVERE, "Error al guardar el pedido: " + ex.getMessage());
        }
    }
    
    public void enviarReferenciaBancaria(){
        Configuracion conf = this.em.createQuery("SELECT c FROM Configuracion c WHERE c.idEmpresa = :empresa", Configuracion.class)
                .setParameter("empresa", this.pel.getIdEmpresa())
                .getSingleResult();     
        NumberFormat currencyFormatter = NumberFormat.getCurrencyInstance(new Locale("es", "MX"));
        double totalAdepositar = this.pel.getMontoTotal() + this.pel.getCostoEnvio();
        String totalProductos = currencyFormatter.format(this.pel.getMontoTotal());
        String totalEnvio = currencyFormatter.format(this.pel.getCostoEnvio());
        String totalEnMoneda = currencyFormatter.format(totalAdepositar);
        String asunto = "Proceso de pago de tu pedido No. " + this.pel.getConsecutivo();    
        String mensajeHTML = "<html>"
                + "<body style='font-family: Arial, sans-serif; background-color: #f4f4f4; margin: 0; padding: 0;'>"
                + "<div style='width: 100%; max-width: 600px; margin: 20px auto; background-color: #ffffff; border-radius: 8px; box-shadow: 0 0 10px rgba(0, 0, 0, 0.1); overflow: hidden;'>"
                + "<div style='background-color: #007bff; color: #ffffff; padding: 20px; text-align: center;'>"
                + "<h1 style='margin: 0;'>Proceso de pago</h1>"
                + "</div>"
                + "<div style='padding: 20px; color: #555555;'>"
                + "<p>¡Hola! <strong>" + this.pel.getIdCliente().getIdPersona().getNombre() + "</strong>,</p>"
                + "<p>Tu pedido #" + this.pel.getConsecutivo() + " ha sido confirmado. Para completarlo, por favor realiza el pago con la siguiente información:</p>"
                + "<div style='text-align: center; margin: 30px 0;'>"
                + "<p style='font-size: 16px; font-weight: bold; margin-bottom: 5px; color: #333;'>Referencia de pago:</p>"
                + "<span style='display: inline-block; padding: 10px 20px; background-color: #f0f0f0; color: #000; font-size: 18px; font-weight: bold; border-radius: 5px; border: 1px dashed #ccc;'>"
                + pel.getReferenciaPago() + "</span>"
                + "<p style='font-size: 16px; font-weight: bold; margin-top: 20px;'>Total de los productos: " + totalProductos + "</p>"
                + "<p style='font-size: 16px; font-weight: bold; margin-top: 20px;'>Costo de envío: " + totalEnvio + "</p>"
                + "<p style='font-size: 16px; font-weight: bold; margin-top: 20px;'>Total a depositar:</p>"
                + "<p style='font-size: 24px; font-weight: bold; color: #28a745; margin-top: 5px;'>" + totalEnMoneda + "</p>"
                + "</div>"
                + (this.pel.getFechaLimite() != null ? "<p>Asegúrate de realizar el pago antes de la fecha límite ("+ (new SimpleDateFormat("dd/MM/yyyy")).format(this.pel.getFechaLimite()) +") para evitar la cancelación del pedido.</p>" : "")
                + "<p style=\"margin-bottom: 20px;\">Puedes ver el estado de tu pedido en cualquier momento haciendo clic en el siguiente botón.</p>"
                // Button
                + "<table border=\"0\" cellpadding=\"0\" cellspacing=\"0\" width=\"100%\">"
                + "<tr><td align=\"center\" style=\"padding: 20px 0;\">"
                + "<a href=\"" + conf.getUrlWeb() + "/seguimiento.php?token=" + this.pel.getTrackingToken() + "\" style=\"display: inline-block; background-color: #007bff; color: #ffffff; padding: 12px 24px; border-radius: 5px; text-decoration: none; font-weight: bold;\">Ver seguimiento</a>"
                + "</td></tr>"
                + "</table>"
                + "<p>Gracias por tu compra.</p>"
                + "<p>Saludos,<br/>El equipo de " + this.pel.getIdEmpresa().getRazonSocial() + "</p>"
                + "</div>"
                + "<div style='background-color: #eeeeee; text-align: center; padding: 15px; font-size: 12px; color: #999999;'>"
                + "<p>&copy; " + this.pel.getIdEmpresa().getRazonSocial() + ". Todos los derechos reservados.</p>"
                + "</div>"
                + "</div>"
                + "</body>"
                + "</html>";
        
        FacesUtil.addSuccessMessage(null, "Mensaje enviado", "");
        new TaskSendNotificationMail(this.pel.getIdContacto().getCorreoElectronico(), asunto, conf, mensajeHTML);
    }
    
    public void enviarCorreo(PedidoEnLinea pedido) {
        Configuracion conf = this.em.createQuery("SELECT c FROM Configuracion c WHERE c.idEmpresa = :empresa", Configuracion.class)
                .setParameter("empresa", pedido.getIdEmpresa())
                .getSingleResult();
                
        
        String asunto = "Actualización de tu pedido No. " + pedido.getConsecutivo();    
        String mensajeHTML = "<html>"
            + "<body style='font-family: Arial, sans-serif; background-color: #f4f4f4; margin: 0; padding: 0;'>"
            + "<div style='width: 100%; max-width: 600px; margin: 20px auto; background-color: #ffffff; border-radius: 8px; box-shadow: 0 0 10px rgba(0, 0, 0, 0.1); overflow: hidden;'>"
            + "<div style='background-color: #007bff; color: #ffffff; padding: 20px; text-align: center;'>"
            + "<h1 style='margin: 0;'>Actualización de tu pedido</h1>"
            + "</div>"
            + "<div style='padding: 20px; color: #555555;'>"
            + "<p>Hola <strong>" + pedido.getIdCliente().getIdPersona().getNombre() + "</strong>,</p>"
            + "<p>Queremos informarte que el estado de tu pedido número <strong>" + pedido.getConsecutivo() + "</strong> ha sido actualizado.</p>"
            + "<div style='text-align: center; margin: 30px 0;'>"
            + "<span style='display: inline-block; padding: 10px 20px; background-color: #28a745; color: #ffffff; font-size: 18px; font-weight: bold; border-radius: 5px;'>"
            + pedido.getIdEstatusPedido().getNombre()
            + "</span>"
            + "</div>"
            + "<p style=\"margin-bottom: 20px;\">Puedes ver el estado de tu pedido en cualquier momento haciendo clic en el siguiente botón.</p>"
                // Button
                + "<table border=\"0\" cellpadding=\"0\" cellspacing=\"0\" width=\"100%\">"
                + "<tr><td align=\"center\" style=\"padding: 20px 0;\">"
                + "<a href=\"" + conf.getUrlWeb() + "/seguimiento.php?token=" + pedido.getTrackingToken() + "\" style=\"display: inline-block; background-color: #007bff; color: #ffffff; padding: 12px 24px; border-radius: 5px; text-decoration: none; font-weight: bold;\">Ver seguimiento</a>"
                + "</td></tr>"
                + "</table>"
            + "<p>Gracias por tu compra.</p>"
            + "<p>Saludos cordiales,<br/>El equipo de "+ pedido.getIdEmpresa().getRazonSocial() +"</p>"
            + "</div>"
            + "<div style='background-color: #eeeeee; text-align: center; padding: 15px; font-size: 12px; color: #999999;'>"
            + "<p>&copy; "+ pedido.getIdEmpresa().getRazonSocial() + ". Todos los derechos reservados.</p>"
            + "</div>"
            + "</div>"
            + "</body>"
            + "</html>";
        
        new TaskSendNotificationMail(pedido.getIdContacto().getCorreoElectronico(), asunto, conf, mensajeHTML);
    }
    
    public int getTotalProductos(){
        int total = 0;
        if (this.lstDetalle != null){
            for(PedidoEnLineaDetalle det : this.lstDetalle){
                if(det != null && det.getCantidad() != null){
                    total += det.getCantidad().intValue();
                }
            }
        }
        
        return total;
    }
    
    public void generarRecibo(PedidoEnLinea pel) throws IOException{        
        try {
            String host = MyUtil.getVariableAmbiente("main_host");
            String port = MyUtil.getVariableAmbiente("jasper_port");
            String url = MyUtil.getVariableAmbiente("path_reporte");
            String nombre_reporte = "&reportUnit=/reportes/ticket_line&ID_VENTA=" + pel.getIdPedidoEnLinea();

            String fileName = "myticket".concat(String.valueOf(pel.getIdPedidoEnLinea())).concat(".pdf");
            String path = FacesContext.getCurrentInstance().getExternalContext().getRealPath("/");
            path = path.concat("/tmp/");
            path = path.concat(fileName);
            url = host + ":" + port + "/" + url + nombre_reporte;
            InputStream in = null;
            in = new URL(url).openStream();
            Files.copy(in, Paths.get(path), StandardCopyOption.REPLACE_EXISTING);
            this.tmpFile = "/tmp/" + fileName;
            this.tmpFileToPrint = url;
            LOG.log(Level.INFO, this.tmpFile);

            PrimeFaces.current().executeScript("PF('poppreview').show();");
        } catch (Exception ee) {
        }       
    }
    
    public void reImprimeTicket() {
        AmxPrintConf impr = new AmxPrintConf();
        impr.setComputerId(this.tiendaDispositivo.getComputadoraId());
        impr.setPrinterId(this.tiendaDispositivo.getImpresoraTicketId());
        impr.setFileToPrint(this.tmpFileToPrint);
        List<AmxPrintConf> lst = new ArrayList<>();
        lst.add(impr);
        this.impresionBean.setImpresion(lst);
        this.impresionBean.enviar_impresion();
    }
    
    public void borrar_archivo_temporal() {
        try {
            String path = FacesContext.getCurrentInstance().getExternalContext().getRealPath("/");
            path = path.concat(this.tmpFile);
            File file = new File(path);
            if (file.exists()) {
                file.delete();
            }
        } catch (Exception ee) {
        }
    }
    
    public void cotizador(){
        this.cotizarEnvioBean.setPel(this.pel);
        try{
            Contacto contacto = this.em.createQuery("SELECT c FROM Contacto c WHERE c.idTienda = :tienda", Contacto.class)
                .setParameter("tienda", this.tienda)
                .getSingleResult();
            this.cotizarEnvioBean.setContacto(contacto);
        }catch(Exception ee){           
        }
        
        this.cotizarEnvioBean.abrirCotizador();
    }
    
    public void obtenerCostoEnvio() {
        try {
            if (this.cotizarEnvioBean.getPel() != null) {
                this.pel.setCostoEnvio(this.cotizarEnvioBean.getPel().getCostoEnvio() + this.cotizarEnvioBean.getValorSos());
            }
        } catch (Exception ee) {
        }
    }
}