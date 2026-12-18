/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package com.misistemavendemas.bean;

import com.misistemavendemas.clases.AmxPrintConf;
import com.misistemavendemas.datamodel.AlmacenProductoLazyDataModel;
import com.misistemavendemas.entities.AlmacenProducto;
import com.misistemavendemas.entities.EmpleadoTienda;
import com.misistemavendemas.entities.Entrada;
import com.misistemavendemas.entities.EntradaProducto;
import com.misistemavendemas.entities.Tienda;
import com.misistemavendemas.entities.TiendaDispositivo;
import com.misistemavendemas.entities.Usuario;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.OutputStream;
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
import jakarta.faces.event.AjaxBehaviorEvent;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import javax.sql.DataSource;
import com.misistemavendemas.entities.Empresa;
import com.misistemavendemas.entities.Linea;
import com.misistemavendemas.entities.Marca;
import com.misistemavendemas.util.FacesUtil;
import com.misistemavendemas.util.MyUtil;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.math.BigDecimal;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;
import jakarta.faces.application.FacesMessage;
import org.primefaces.PrimeFaces;
import org.primefaces.component.inputnumber.InputNumber;
import org.primefaces.model.DefaultStreamedContent;
import org.primefaces.model.LazyDataModel;
import org.primefaces.model.StreamedContent;

/**
 *
 * @author AtahualpaMx
 */
@ViewScoped
@Named("codigoBarrasBean")
public class CodigoBarrasBean implements Serializable{
    @PersistenceContext(unitName = "amx-corePU")
    private EntityManager em;
    @Resource(mappedName="jdbc/amx") DataSource datasource;
    @Inject
    ProductoBean productoBean;
    @Inject
    private ImpresionBean impresionBean;
    private static final Logger LOG = Logger.getLogger(CodigoBarrasBean.class.getCanonicalName());
    private StreamedContent media;
    private StreamedContent fileTxt;
    ResourceBundle bundleMessage;
    private Tienda tienda;
    private Marca marca;
    private Linea linea;
    private Empresa empresa;
    private String modelo;
    private boolean verOtrasTiendas;
    private Map<Integer, Integer> cantidadesSeleccionadasParaImprimir; // Key: AlmacenProducto ID, Value: Quantity to print
    private int totalImprimir; 
    private List<AlmacenProducto> lstAlmacenProducto;
    private List<AlmacenProducto> lstProductosSeleccionados;
    private List<Marca> lstMarca;
    private List<Linea> lstLinea;
    private LazyDataModel<AlmacenProducto> lazyModelProducto;
    private ByteArrayOutputStream outputStream;
    private String archivoPdf;
    private Query query;
    private static final int MAX_RESULTS = 200;

    public Map<Integer, Integer> getCantidadesSeleccionadasParaImprimir() {
        return cantidadesSeleccionadasParaImprimir;
    }

    public void setCantidadesSeleccionadasParaImprimir(Map<Integer, Integer> cantidadesSeleccionadasParaImprimir) {
        this.cantidadesSeleccionadasParaImprimir = cantidadesSeleccionadasParaImprimir;
    }

    public LazyDataModel<AlmacenProducto> getLazyModelProducto() {
        return lazyModelProducto;
    }

    public void setLazyModelProducto(LazyDataModel<AlmacenProducto> lazyModelProducto) {
        this.lazyModelProducto = lazyModelProducto;
    }

    public int getTotalImprimir() {
        return totalImprimir;
    }

    public void setTotalImprimir(int totalImprimir) {
        this.totalImprimir = totalImprimir;
    }

    public List<Marca> getLstMarca() {
        return lstMarca;
    }

    public void setLstMarca(List<Marca> lstMarca) {
        this.lstMarca = lstMarca;
    }

    public List<Linea> getLstLinea() {
        return lstLinea;
    }

    public void setLstLinea(List<Linea> lstLinea) {
        this.lstLinea = lstLinea;
    }

    public List<AlmacenProducto> getLstProductosSeleccionados() {
        return lstProductosSeleccionados;
    }

    public void setLstProductosSeleccionados(List<AlmacenProducto> lstProductosSeleccionados) {
        this.lstProductosSeleccionados = lstProductosSeleccionados;
    }

    public Marca getMarca() {
        return marca;
    }

    public void setMarca(Marca marca) {
        this.marca = marca;
    }

    public Linea getLinea() {
        return linea;
    }

    public void setLinea(Linea linea) {
        this.linea = linea;
    }

    public String getModelo() {
        return modelo;
    }

    public void setModelo(String modelo) {
        this.modelo = modelo;
    }

    public boolean isVerOtrasTiendas() {
        return verOtrasTiendas;
    }

    public void setVerOtrasTiendas(boolean verOtrasTiendas) {
        this.verOtrasTiendas = verOtrasTiendas;
    }

    public List<AlmacenProducto> getLstAlmacenProducto() {
        return lstAlmacenProducto;
    }

    public void setLstAlmacenProducto(List<AlmacenProducto> lstAlmacenProducto) {
        this.lstAlmacenProducto = lstAlmacenProducto;
    }
    
    public StreamedContent getFileTxt() {
        return fileTxt;
    }

    public void setFileTxt(StreamedContent fileTxt) {
        this.fileTxt = fileTxt;
    }

    public Tienda getTienda() {
        return tienda;
    }

    public void setTienda(Tienda tienda) {
        this.tienda = tienda;
    }

    public String getArchivoPdf() {
        return archivoPdf;
    }

    public void setArchivoPdf(String archivoPdf) {
        this.archivoPdf = archivoPdf;
    }
        
    public StreamedContent getMedia() {
        return media;
    }

    public void setMedia(StreamedContent media) {
        this.media = media;
    }
    
    @PostConstruct
    public void init() {
        try {
            /* Se carga usuario desde la sesión */
            FacesContext fc = FacesContext.getCurrentInstance();
            ExternalContext ec = fc.getExternalContext();
            ec.getSession(true);
            ec.getFlash().setKeepMessages(true);
            HttpSession session = (HttpSession) ec.getSession(false);
            Usuario usuario = (Usuario) session.getAttribute("amxUsr");
            if (usuario != null) {
                List<EmpleadoTienda> lstEmpTien = new ArrayList<>();
                lstEmpTien = usuario.getIdEmpleado().getEmpleadoTiendaList();
                this.empresa = usuario.getIdEmpresa();
                for (EmpleadoTienda et : lstEmpTien) {
                    if (!et.getBaja()) {
                        this.tienda = et.getIdTienda();
                    }
                }
            }
            
            this.cantidadesSeleccionadasParaImprimir = new HashMap<>();
            this.totalImprimir = 0;
            this.bundleMessage = ResourceBundle.getBundle("mensaje", fc.getViewRoot().getLocale());
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }
    
    public CodigoBarrasBean() {
    }
        
    public void downloadFile() {
        try {
            FacesContext facesContext = FacesContext.getCurrentInstance();
            
            HttpServletResponse response = (HttpServletResponse) facesContext.getExternalContext().getResponse();
            response.reset();
            response.setContentType("application/pdf");
            response.setHeader("Content-disposition", "attachment; filename=" + "mybarcode.pdf");
            
            OutputStream output = response.getOutputStream();
            output.write(outputStream.toByteArray());
            output.close();
            
            facesContext.responseComplete();
        } catch (Exception e) {
            LOG.log(Level.SEVERE, e.getMessage(),e);
        }
    }
    
    public TiendaDispositivo getDispositivos(){
        String printerId = "";
        try{
            this.query = this.em.createQuery("SELECT d FROM TiendaDispositivo d "
                    + "WHERE d.idTienda = :idTienda AND d.baja = false "
                    + "AND d.actual = true ", TiendaDispositivo.class);
            this.query.setParameter("idTienda", this.tienda);
            TiendaDispositivo td = new TiendaDispositivo();
            td = (TiendaDispositivo) this.query.setMaxResults(1).getSingleResult();
            return td;
        }catch(Exception e){
            LOG.log(Level.SEVERE, e.getMessage(),e);
        }
        
        return null;
    }
    
    public String getPrintNoideApiKey(){
        String printerId = "";
        try{
            this.query = this.em.createQuery("SELECT d FROM TiendaDispositivo d "
                    + "WHERE d.idTienda = :idTienda AND d.baja = false "
                    + "AND d.actual = true ", TiendaDispositivo.class);
            this.query.setParameter("idTienda", this.tienda);
            TiendaDispositivo td = new TiendaDispositivo();
            td = (TiendaDispositivo) this.query.setMaxResults(1).getSingleResult();
            return td.getPrintNodeApiKey();
        }catch(Exception e){
            LOG.log(Level.SEVERE, e.getMessage(),e);
        }
        
        return printerId;
    }
    
    public void borrar_archivo_temporal() {
        try {
            String path = FacesContext.getCurrentInstance().getExternalContext().getRealPath("/");
            String pathPdf = path.concat(this.archivoPdf);
            String pathTxt = path.concat("tmp/").concat(this.fileTxt.getName());
            File file = new File(pathPdf);
            if(file.delete()){
                LOG.log(Level.INFO, null, "Se borró el archivo: "+this.archivoPdf);
            }else{
                LOG.log(Level.INFO, null, "No se pudo borrar el archivo: "+this.archivoPdf);
            }
            
            /* SE borra el archivo txt */
            this.fileTxt = null;
            File fileTxt = new File(pathTxt);
            if(fileTxt.delete()){
                LOG.log(Level.INFO, null, "Se borró el archivo: TxT");
            }else{
                fileTxt.deleteOnExit();
                LOG.log(Level.INFO, null, "No se pudo borrar el archivo Txt");
            }
        } catch (Exception ee) {
        }
    }
    
    public void buscar_productos(){
        this.lstProductosSeleccionados = null;
        this.cantidadesSeleccionadasParaImprimir = new HashMap<>();
        this.marca = null;
        this.modelo = "";
        this.linea = null;
        this.verOtrasTiendas = false;
        
        cargar_catalogos_busqueda();
        PrimeFaces.current().executeScript("PF('popproductob').show();");
    }
    
    public void cargar_catalogos_busqueda() {
        this.productoBean.cargar_catalogos();
        this.lstMarca = new ArrayList<>();
        this.lstMarca = this.productoBean.getLstMarca();
        this.lstLinea = new ArrayList<>();
        this.lstLinea = this.productoBean.getLstLinea();
        this.lstAlmacenProducto = null;
    }
    
    private boolean validarParametros() {
        return this.marca == null && this.linea == null && (this.modelo == null || this.modelo.isEmpty());
    }

    public void cargar_producto_almacen() {
        try {
            if (this.marca == null && this.linea == null && (this.modelo == null || this.modelo.equals(""))) {
                FacesUtil.addErrorMessage(null, this.bundleMessage.getString("error_parametro"), "");
            } else {
                this.lazyModelProducto = new AlmacenProductoLazyDataModel(this.em, this.marca, this.linea, this.modelo, null, null, this.verOtrasTiendas, null, this.empresa, this.tienda);
            }
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }
    
    private void recalcularTotalImprimir() { // Changed to private and renamed
        this.totalImprimir = this.cantidadesSeleccionadasParaImprimir.values().stream()
                                  .mapToInt(Integer::intValue)
                                  .sum();
    }
    
    public void agregar_seleccionado(AjaxBehaviorEvent event) {
        try {
            InputNumber in = (InputNumber) event.getComponent();
            AlmacenProducto ap = (AlmacenProducto) event.getComponent().getAttributes().get("currentAlmacenProducto"); // Use the updated attribute name

            // Get the new quantity from the input field. If it's null (e.g., empty field), treat as 0.
            int nuevaCantidad = (in.getValue() != null) ? Integer.parseInt(String.valueOf(in.getValue())) : 0;

            if (ap != null) {
                Integer apId = ap.getIdAlmacenProducto(); // Assuming this is your unique ID

                if (nuevaCantidad > 0) {
                    this.cantidadesSeleccionadasParaImprimir.put(apId, nuevaCantidad);
                } else {
                    // If quantity is 0 or less, remove from selected list
                    this.cantidadesSeleccionadasParaImprimir.remove(apId);
                }

                recalcularTotalImprimir(); // Recalculate total after change

                // OPTIONAL: Update a specific growl message for feedback
                FacesContext.getCurrentInstance().addMessage(null, new FacesMessage(FacesMessage.SEVERITY_INFO, "Cantidad para " + ap.getIdProductoColorTipoMaterial().getIdProducto().getClave() + " actualizada", "Total a imprimir: " + this.totalImprimir));
            }

        } catch (Exception ee) {
            LOG.log(Level.SEVERE, "Error al agregar/actualizar seleccionado: " + ee.getMessage(), ee);
            FacesContext.getCurrentInstance().addMessage(null, new FacesMessage(FacesMessage.SEVERITY_ERROR, "Error", "No se pudo actualizar la cantidad."));
            PrimeFaces.current().ajax().update("growl_barras"); // Update your growl ID
        }
    }
    
    public int prod_seleccionado(AlmacenProducto ap) {
        try {
            if (this.cantidadesSeleccionadasParaImprimir != null && ap != null) {
                return this.cantidadesSeleccionadasParaImprimir.getOrDefault(ap.getIdAlmacenProducto(), 0);
            }
        } catch (Exception ee) {
            return 0;
        }
        return 0;
    }
       
    public void generarCodigoPdf(Entrada entrada){
         try {
            this.generarCodigoTxt(entrada);
            PrimeFaces.current().executeScript("PF('poppbarcode').show();");
        } catch (Exception e) {
            LOG.log(Level.SEVERE, e.getMessage(), e);
        }
    }

    public void generarCodigoTxt(Entrada entrada) {
        try {
            // Clear any previous selections before populating for the new Entrada
            this.cantidadesSeleccionadasParaImprimir.clear();

            String queryStr = "SELECT ep, ap FROM EntradaProducto ep "
                    + "JOIN AlmacenProducto ap ON ap.idAlmacen = ep.idEntrada.idAlmacen "
                    + "AND ap.idProductoColorTipoMaterial = ep.idProductoColorTipoMaterial "
                    + "AND ap.idTalla = ep.idTalla "
                    + "WHERE ep.baja = false AND ep.idEntrada = :entrada AND ap.baja = false";

            // Use TypedQuery if possible, otherwise keep Query and cast results
            Query typedQuery = this.em.createQuery(queryStr, Object[].class);
            typedQuery.setParameter("entrada", entrada);
            List<Object[]> results = typedQuery.getResultList();

            // Process the query results and populate cantidadesSeleccionadasParaImprimir
            for (Object[] result : results) {
                EntradaProducto ep = (EntradaProducto) result[0];
                AlmacenProducto ap = (AlmacenProducto) result[1];

                // Clave: ID de AlmacenProducto, Valor: Integer
                if (ep.getCantidad() != null && ep.getCantidad().compareTo(BigDecimal.ZERO) > 0) {
                    this.cantidadesSeleccionadasParaImprimir.put(ap.getIdAlmacenProducto(), ep.getCantidad().intValue());
                }
            }

            // If there are products with quantities for printing, generate the PDF
            if (!this.cantidadesSeleccionadasParaImprimir.isEmpty()) {
                String cveEntrada = generarCodigoEntrada(entrada);
                // Call your PDF generation method. It should now rely on 'cantidadesSeleccionadasParaImprimir'.
                generarPdfParaProductos(cveEntrada);
            } else {
                // Optionally add a message if no products found for printing
                LOG.log(Level.INFO, "No se encontraron productos activos o con cantidad para generar códigos para la entrada: {0}", entrada.getIdEntrada());
            }

        } catch (Exception ee) {
            LOG.log(Level.SEVERE, "Error al generar el código para la entrada: " + ee.getMessage(), ee);
        }
    }
    
    public String generarCodigoEntrada(Entrada entrada) {
        String codigoEntrada = "";
        String consecutivo = String.format("%04d", entrada.getConsecutivo());
        try {
            StringBuilder builder = new StringBuilder();
            builder.append(entrada.getIdTipoEntrada().getCodigo());
            builder.append("-");
            builder.append(consecutivo);
            builder.append("-").append(entrada.getAnio());
            codigoEntrada = builder.toString();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }

        return codigoEntrada;
    }

    public void generarPdfParaProductos(String cveEntrada) {
        try {
            String url = generarUrlPrint();
            URL urlPdf = new URL(url);
            HttpURLConnection connection = (HttpURLConnection) urlPdf.openConnection();
            connection.setRequestMethod("GET");
            connection.setDoOutput(true);
            InputStream inputStream = connection.getInputStream();

            this.fileTxt = DefaultStreamedContent.builder()
                    .contentType("application/pdf")
                    .name("codigos_barras_"+cveEntrada+".pdf")
                    .stream(() -> {
                        try {
                            return new ByteArrayInputStream(inputStream.readAllBytes());
                        } catch (Exception e) {
                            e.printStackTrace();
                            return null;
                        }
                    })
                    .build();
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error al generar el PDF: " + e.getMessage(), e);
        }
    }
    
    private String generarUrlPrint() {
        String host = MyUtil.getVariableAmbiente("main_host");
        String port = MyUtil.getVariableAmbiente("jasper_port");
        String url = MyUtil.getVariableAmbiente("path_reporte");
        String nombre_reporte = "&reportUnit=/reportes/etiqueta&ID_ALMACEN_PRODUCTO=";
        String ids = this.cantidadesSeleccionadasParaImprimir.entrySet().stream()
                .flatMap(entry -> Collections.nCopies(entry.getValue(), entry.getKey().toString()).stream())
                .collect(Collectors.joining(","));
        nombre_reporte = nombre_reporte.concat(ids);
        url = host + ":" + port + "/" + url + nombre_reporte;
        return url;
    }

    public void imprimir_etiquetas() {
        if(this.cantidadesSeleccionadasParaImprimir == null){
            FacesUtil.addErrorMessage(null, this.bundleMessage.getString("sin_registros"), "");
        }else{
            if (!this.cantidadesSeleccionadasParaImprimir.isEmpty()) {
                List<AmxPrintConf> lst = new ArrayList<>();
                String url = generarUrlPrint();
                AmxPrintConf impr = new AmxPrintConf();
                TiendaDispositivo td = this.getDispositivos();
                impr.setComputerId(td.getComputadoraId());
                impr.setPrinterId(td.getImpresoraEtiquetaNombre());
                impr.setFileToPrint(url);
                lst.add(impr);
                this.impresionBean.setImpresion(lst);
                this.impresionBean.enviar_impresion();
                PrimeFaces.current().executeScript("PF('popproducto').hide();");
                PrimeFaces.current().executeScript("PF('poppbarcode').hide();");
            }
        }        
    }

    public void limpiarTablaProductos() {
        borrar_archivo_temporal();
        this.lstAlmacenProducto = null;
        this.lstProductosSeleccionados = null;
        this.marca = null;
        this.linea = null;
        this.modelo = "";
        this.verOtrasTiendas = false;
        this.totalImprimir = 0;
        PrimeFaces.current().executeScript("PF('wvprod').clearFilters();");
    }
}
