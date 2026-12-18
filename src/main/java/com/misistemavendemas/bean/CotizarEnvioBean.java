package com.misistemavendemas.bean;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.misistemavendemas.clases.dipomex.CodigoPostal;
import com.misistemavendemas.clases.skydropx.errors.RespuestaError;
import com.misistemavendemas.clases.skydropx.oauth.AccessToken;
import com.misistemavendemas.clases.skydropx.oauth.OAuthClientCredentials;
import com.misistemavendemas.clases.skydropx.quota.Address;
import com.misistemavendemas.clases.skydropx.quota.ExtraFee;
import com.misistemavendemas.clases.skydropx.quota.Parcel;
import com.misistemavendemas.clases.skydropx.quota.Quotation;
import com.misistemavendemas.clases.skydropx.quota.QuotationRequest;
import com.misistemavendemas.clases.skydropx.quota.QuotationResponse;
import com.misistemavendemas.clases.skydropx.quota.Rate;
import com.misistemavendemas.clases.skydropx.ship.Shipment;
import com.misistemavendemas.clases.skydropx.ship.ShipmentWrapper;
import com.misistemavendemas.clases.skydropx.quota.Package;
import com.misistemavendemas.clases.skydropx.ship.Protect;
import com.misistemavendemas.clases.skydropx.ship.ProtectRequest;
import com.misistemavendemas.clases.skydropx.ship.ProtectionResponse;
import com.misistemavendemas.clases.skydropx.ship.ShipmentResponse;
import com.misistemavendemas.datamodel.CartaPorteLazyDataModel;
import com.misistemavendemas.entities.CartaPorte;
import com.misistemavendemas.entities.Ciudad;
import com.misistemavendemas.entities.Colonia;
import com.misistemavendemas.entities.Contacto;
import com.misistemavendemas.entities.Empresa;
import com.misistemavendemas.entities.Estado;
import com.misistemavendemas.entities.PedidoEnLinea;
import com.misistemavendemas.entities.Servicio;
import com.misistemavendemas.entities.TipoEmpaque;
import com.misistemavendemas.entities.Usuario;
import com.misistemavendemas.util.FacesUtil;
import com.misistemavendemas.util.MyGsonBuilder;
import jakarta.inject.Named;
import jakarta.faces.view.ViewScoped;
import java.io.Serializable;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;
import jakarta.annotation.PostConstruct;
import jakarta.faces.context.ExternalContext;
import jakarta.faces.context.FacesContext;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import jakarta.servlet.http.HttpSession;
import org.primefaces.PrimeFaces;
import org.primefaces.model.LazyDataModel;

/**
 *
 * @author AtahualpaCreativo
 */
@Named(value = "cotizarEnvioBean")
@ViewScoped
public class CotizarEnvioBean implements Serializable {
    @PersistenceContext(unitName = "amx-corePU")
    private EntityManager em;
    private static final Logger LOG = Logger.getLogger(CotizarEnvioBean.class.getCanonicalName());
    private Servicio servicio;
    private Empresa empresa;
    private AccessToken token;
    private QuotationResponse quotaResp;
    private Address addressFrom;
    private Address addressTo;
    private Parcel paqueteValor;
    private Package pack;
    private Shipment shipment;
    private ShipmentWrapper shipWrap;
    private Rate rate;
    private CodigoPostal codigoPostalFrom;
    private CodigoPostal codigoPostalTo;
    private PedidoEnLinea pel;
    private Contacto contacto;
    private TipoEmpaque selectedTipoEmpaque;
    private CartaPorte selectedCartaPorte;
    private boolean collapsed = true;
    private double valorSos = 0d;
    private double porcentaje = 0.01d;
    private List<TipoEmpaque> lstTipoEmpaque;
    private Map<String, String> feeDictionary;
    private LazyDataModel<CartaPorte> lazyCartaPorte;
    private List<Package> lstPack;

    public CartaPorte getSelectedCartaPorte() {
        return selectedCartaPorte;
    }

    public void setSelectedCartaPorte(CartaPorte selectedCartaPorte) {
        this.selectedCartaPorte = selectedCartaPorte;
        if (selectedCartaPorte != null) {
            this.pack.setConsignment_note(selectedCartaPorte.getClave());
        } else {
            this.pack.setConsignment_note(null);
        }
    }
    
    public TipoEmpaque getSelectedTipoEmpaque() {
        return selectedTipoEmpaque;
    }

    public void setSelectedTipoEmpaque(TipoEmpaque selectedTipoEmpaque) {
        this.selectedTipoEmpaque = selectedTipoEmpaque;
        if (selectedTipoEmpaque != null) {
            this.pack.setPackage_type(selectedTipoEmpaque.getClave());
        } else {
            this.pack.setPackage_type(null);
        }
    }

    public double getValorSos() {
        return valorSos;
    }

    public void setValorSos(double valorSos) {
        this.valorSos = valorSos;
    }

    public boolean isCollapsed() {
        return collapsed;
    }

    public void setCollapsed(boolean collapsed) {
        this.collapsed = collapsed;
    }

    public Rate getRate() {
        return rate;
    }

    public void setRate(Rate rate) {
        this.rate = rate;
    }

    public List<TipoEmpaque> getLstTipoEmpaque() {
        return lstTipoEmpaque;
    }

    public void setLstTipoEmpaque(List<TipoEmpaque> lstTipoEmpaque) {
        this.lstTipoEmpaque = lstTipoEmpaque;
    }

    public List<Package> getLstPack() {
        return lstPack;
    }

    public void setLstPack(List<Package> lstPack) {
        this.lstPack = lstPack;
    }

    public Package getPack() {
        return pack;
    }

    public void setPack(Package pack) {
        this.pack = pack;
    }

    public Shipment getShipment() {
        return shipment;
    }

    public void setShipment(Shipment shipment) {
        this.shipment = shipment;
    }    
        
    public LazyDataModel<CartaPorte> getLazyCartaPorte() {
        return lazyCartaPorte;
    }

    public void setLazyCartaPorte(LazyDataModel<CartaPorte> lazyCartaPorte) {
        this.lazyCartaPorte = lazyCartaPorte;
    }
    
    public String getTranslatedFee(String code){
        return feeDictionary.getOrDefault(code, code);
    }
    
    public Contacto getContacto() {
        return contacto;
    }

    public void setContacto(Contacto contacto) {
        this.contacto = contacto;
    }

    public PedidoEnLinea getPel() {
        return pel;
    }

    public void setPel(PedidoEnLinea pel) {
        this.pel = pel;
    }

    public QuotationResponse getQuotaResp() {
        return quotaResp;
    }

    public void setQuotaResp(QuotationResponse quotaResp) {
        this.quotaResp = quotaResp;
    }

    public CodigoPostal getCodigoPostalFrom() {
        return codigoPostalFrom;
    }

    public void setCodigoPostalFrom(CodigoPostal codigoPostalFrom) {
        this.codigoPostalFrom = codigoPostalFrom;
    }

    public CodigoPostal getCodigoPostalTo() {
        return codigoPostalTo;
    }

    public void setCodigoPostalTo(CodigoPostal codigoPostalTo) {
        this.codigoPostalTo = codigoPostalTo;
    }
    
    public Servicio getServicio() {
        return servicio;
    }

    public void setServicio(Servicio servicio) {
        this.servicio = servicio;
    }

    public Address getAddressFrom() {
        return addressFrom;
    }

    public void setAddressFrom(Address addressFrom) {
        this.addressFrom = addressFrom;
    }

    public Address getAddressTo() {
        return addressTo;
    }

    public void setAddressTo(Address addressTo) {
        this.addressTo = addressTo;
    }

    public Parcel getPaqueteValor() {
        return paqueteValor;
    }

    public void setPaqueteValor(Parcel paqueteValor) {
        this.paqueteValor = paqueteValor;
    }  

    public List<Rate> getSuccessfulRates() {
        // If there's no response or no rates, return an empty list to avoid NullPointerExceptions
        if (this.quotaResp == null || this.quotaResp.getRates() == null) {
            return Collections.emptyList();
        }

        // Use a stream to filter and collect only the successful rates
        return this.quotaResp.getRates().stream()
                .filter(rate -> rate.isSuccess())
                .collect(Collectors.toList());
    }
   
    @PostConstruct
    public void init(){
        try {
            /* Se carga usuario desde la sesión */
            FacesContext fc = FacesContext.getCurrentInstance();
            ExternalContext ec = fc.getExternalContext();            
            ec.getSession(true);
            ec.getFlash().setKeepMessages(true);
            HttpSession session = (HttpSession) ec.getSession(false);
            Usuario usuario = (Usuario) session.getAttribute("amxUsr");    
            
            if(usuario != null){
                this.empresa = usuario.getIdEmpresa();
                Query q = this.em.createQuery("SELECT s FROM Servicio s WHERE s.idEmpresa = :empresa AND s.idTipoServicio.nombre = :servicio", Servicio.class)
                        .setParameter("empresa", this.empresa)
                        .setParameter("servicio", "SKYDROPX");
                this.servicio = q.getResultList().size() == 0 ? null : (Servicio) q.getSingleResult();
            }
            
            if(this.servicio != null){
                feeDictionary = new HashMap<>();
                feeDictionary.put("EXTENDED_AREA_FEE", "Cargo por área extendida");
                feeDictionary.put("FUEL_SURCHARGE_FEE", "Recargo por combustible");

                lazyCartaPorte = new CartaPorteLazyDataModel(this.em);
            }
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }
    
    public CotizarEnvioBean() {
    }
    
    public void cpChangeFrom(){
        try {
            Query qcp = this.em.createQuery("SELECT c FROM Colonia c WHERE c.dCodigo = :cp ORDER BY c.dAsenta", Colonia.class)
                    .setParameter("cp", addressFrom.getPostal_code());
            List<Colonia> lstColonia = qcp.getResultList();
            // Procesa la respuesta
            if (!lstColonia.isEmpty()) {
                Colonia simple = new Colonia();
                simple = lstColonia.get(0);
                CodigoPostal codPost = new CodigoPostal();
                codPost.setEstado(simple.getDEstado());
                codPost.setMunicipio(simple.getDmnpio());
                codPost.setCodigo_postal(simple.getDCodigo());
                List<String> nombreColonias = lstColonia.stream().map(c -> c.getDAsenta()).collect(Collectors.toList());
                codPost.setColonias(nombreColonias);
                
                this.codigoPostalFrom = codPost;
                Estado estado = this.em.createQuery("SELECT e FROM Estado e WHERE e.nombre = :estado", Estado.class)
                        .setParameter("estado", this.codigoPostalFrom.getEstado())
                        .getSingleResult();
                
                Ciudad ciudad = this.em.createQuery("SELECT c FROM Ciudad c WHERE c.idEstado = :estado AND c.nombre LIKE CONCAT('%',:ciudad,'%')", Ciudad.class)
                        .setParameter("estado", estado)
                        .setParameter("ciudad", this.codigoPostalFrom.getMunicipio())
                        .setMaxResults(1)
                        .getSingleResult();
                
                this.addressFrom.setArea_level1(estado.getNombre());
                this.addressFrom.setArea_level2(ciudad.getNombre());
                this.addressFrom.setCountry_code(estado.getIdPais().getIso());
                
            } else {
                FacesUtil.addErrorMessage(null, "Código postal inexistente, verifique", "");
                LOG.log(Level.SEVERE, "No se pudo conectar al servicio: ");
            }
        } catch (Exception ex) {
            LOG.log(Level.SEVERE, "No se pudo conectar al servicio: ");
        }
    }
    
    public void cpChangeTo(){
        try {
            Query qcp = this.em.createQuery("SELECT c FROM Colonia c WHERE c.dCodigo = :cp ORDER BY c.dAsenta", Colonia.class)
                    .setParameter("cp", addressTo.getPostal_code());
            List<Colonia> lstColonia = qcp.getResultList();
            // Procesa la respuesta
            if (!lstColonia.isEmpty()) {
                Colonia simple = new Colonia();
                simple = lstColonia.get(0);
                CodigoPostal codPost = new CodigoPostal();
                codPost.setEstado(simple.getDEstado());
                codPost.setMunicipio(simple.getDmnpio());
                codPost.setCodigo_postal(simple.getDCodigo());
                List<String> nombreColonias = lstColonia.stream().map(c -> c.getDAsenta()).collect(Collectors.toList());
                codPost.setColonias(nombreColonias);
                
                this.codigoPostalTo= codPost;
                Estado estado = this.em.createQuery("SELECT e FROM Estado e WHERE e.nombre = :estado", Estado.class)
                        .setParameter("estado", this.codigoPostalTo.getEstado())
                        .getSingleResult();
                
                Ciudad ciudad = this.em.createQuery("SELECT c FROM Ciudad c WHERE c.idEstado = :estado AND c.nombre LIKE CONCAT('%',:ciudad,'%')", Ciudad.class)
                        .setParameter("estado", estado)
                        .setParameter("ciudad", this.codigoPostalTo.getMunicipio())
                        .setMaxResults(1)
                        .getSingleResult();
                
                this.addressTo.setArea_level1(estado.getNombre());
                this.addressTo.setArea_level2(ciudad.getNombre());
                this.addressTo.setCountry_code(estado.getIdPais().getIso());
                
            } else {
                FacesUtil.addErrorMessage(null, "Código postal inexistente, verifique", "");
                LOG.log(Level.SEVERE, "No se pudo conectar al servicio: ");
            }
        } catch (Exception ex) {
            LOG.log(Level.SEVERE, "No se pudo conectar al servicio: ");
        }
    }   
    
    private void generarToken(){
         /* Se genera el oauth */
        Gson gson = new Gson();
        OAuthClientCredentials credentials = new OAuthClientCredentials(this.servicio.getApikey(), 
                this.servicio.getApisecret(), "client_credentials", "urn:ietf:wg:oauth:2.0:oob", "", "default orders.create");
        try{
            HttpClient httpClient = HttpClient.newHttpClient();
            String url = this.servicio.getUrlApi()+"oauth/token";
            String requestBody = gson.toJson(credentials);
            HttpRequest request = HttpRequest.newBuilder()
                .uri(new URI(url))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() == 200) {
                String result = response.body();
                this.token = gson.fromJson(result, AccessToken.class);                
            }
        }catch (Exception ex) {
            LOG.log(Level.SEVERE, "No se pudo conectar al servicio: ");
        }
    }
    
    public void abrirCotizador(){
        this.generarToken();
        this.addressFrom = new Address();
        this.addressTo = new Address();
        this.paqueteValor = new Parcel();       
        this.quotaResp = new QuotationResponse();
        if(this.pel != null){
            if(this.contacto != null){
                this.addressFrom.setStreet1(this.contacto.getCalle() + " #" + this.contacto.getNumeroExterior());
                this.addressFrom.setInternal_number(this.contacto.getNumeroInterior());
                this.addressFrom.setPostal_code(String.valueOf(this.contacto.getCodigoPostal()));
                this.addressFrom.setArea_level3(this.contacto.getColonia());
                this.addressFrom.setPhone(this.contacto.getTelefonoMovil());
                this.cpChangeFrom();
            }
            
            this.addressTo.setPostal_code(String.valueOf(this.pel.getIdContacto().getCodigoPostal()));
            this.addressTo.setArea_level3(this.pel.getIdContacto().getColonia());
            this.addressTo.setStreet1(this.pel.getIdContacto().getCalle()+" #"+this.pel.getIdContacto().getNumeroExterior());
            this.addressTo.setInternal_number(this.pel.getIdContacto().getNumeroInterior());
            this.addressTo.setName(this.pel.getIdCliente().getIdPersona().getNombre()+ " " + this.pel.getIdCliente().getIdPersona().getPrimerApellido()+ " " +this.pel.getIdCliente().getIdPersona().getSegundoApellido());
            this.addressTo.setPhone(this.pel.getIdContacto().getTelefonoMovil());
            this.addressTo.setEmail(this.pel.getIdContacto().getCorreoElectronico());
            this.cpChangeTo();
        }
        
        PrimeFaces.current().executeScript("PF('popcotizador').show();");                
        //PrimeFaces.current().executeScript("PF('wdatos').toggle();");
        PrimeFaces.current().executeScript("if (PF('wdatos').cfg.collapsed) { PF('wdatos').toggle(); }");
        this.setCollapsed(true);
        //PrimeFaces.current().executeScript("PF('wdatos').toggle();"); 
    }
    
    public void cotizarEnvio() {
        try {           
            /* Se verifica si el token sigue vigente */
            if (!isTokenValid(this.token.getCreated_at(), this.token.getExpires_in())) {
                this.generarToken();
            }

            Gson gson = MyGsonBuilder.create();

            List<Parcel> lstParcels = new ArrayList<>();
            List<String> lstCarriers = new ArrayList<>();
            lstParcels.add(paqueteValor);
            Quotation cuota = new Quotation();
            cuota.setAddress_from(addressFrom);
            cuota.setAddress_to(addressTo);
            cuota.setParcels(lstParcels);
            cuota.setRequested_carriers(lstCarriers);

            QuotationRequest req = new QuotationRequest();
            req.setQuotation(cuota);

            HttpClient httpClient = HttpClient.newHttpClient();
            String url = this.servicio.getUrlApi() + "quotations";
            String requestBody = gson.toJson(req);
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(new URI(url))
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + this.token.getAccess_token())
                    .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() == 200 || response.statusCode() == 201) {
                String result = response.body();

                // 1. Aplicar trim() antes de buscar '{'
                String trimmedResult = result.trim();
                int jsonStartIndex = trimmedResult.indexOf('{');

                if (jsonStartIndex != -1) {
                    // 2. Usar el trimmedResult para el substring
                    String cleanJson = trimmedResult.substring(jsonStartIndex);
                    try {
                        JsonElement rootElement = JsonParser.parseString(cleanJson);
                        this.quotaResp = gson.fromJson(rootElement, QuotationResponse.class);
                        // Si llega aquí, fue exitoso.
                    } catch (com.google.gson.JsonSyntaxException ex) {
                        // Manejar errores de sintaxis JSON
                        FacesUtil.addErrorMessage(null, "Hubo problemas con el servicio. No se pudo calcular el envío", "El formato de la respuesta es incorrecto.");
                        LOG.log(Level.SEVERE, "Error de sintaxis JSON al cotizar: " + ex.getMessage());
                        LOG.log(Level.SEVERE, "JSON que causó el fallo: " + cleanJson);
                    }
                } else {
                    // Manejar el caso donde no se encuentra el '{' (puede ser una respuesta vacía o texto plano)
                    FacesUtil.addErrorMessage(null, "Respuesta del servidor no válida", "El servidor no devolvió una respuesta JSON esperada.");
                    LOG.log(Level.WARNING, "Respuesta sin '{' de inicio. Cuerpo: " + trimmedResult);
                }
            }
        } catch (Exception ex) {
            LOG.log(Level.SEVERE, "No se pudo calcular el envío", ex);
            FacesUtil.addErrorMessage(null, "Hubo problemas con el servicio. No se pudo calcular el envío", "");
        }
    }
    
    public void crear_envio(Rate rate){
        this.shipment = new Shipment();
        this.shipment.setAddress_to(this.addressTo);
        this.shipment.setAddress_from(this.addressFrom);
        this.shipment.setRate_id(rate.getId());
        this.shipment.setPrinting_format("standard");
        
        this.pack = new Package();     
        this.pack.setPackage_number(1);
        this.pack.setPackage_protected(Boolean.TRUE);
        this.pack.setDeclared_value(2500d);
        this.pack.setHeight(this.paqueteValor.getHeight());
        this.pack.setLength(this.paqueteValor.getLength());
        this.pack.setWidth(this.paqueteValor.getWidth());
        this.pack.setWeight(this.paqueteValor.getWeight());
        
        this.valorSos = (this.pack.getDeclared_value() * this.porcentaje);
        this.lstPack = new ArrayList<>();
        this.lstPack.add(this.pack);
        this.rate = rate;
        
        if(this.pel != null){
            String cost = rate.getTotal();
            for(ExtraFee ex :  rate.getExtra_fees()){
                cost += ex.getValue();
            }
            
            this.pel.setCostoEnvio(Double.parseDouble(cost));
            this.rate.setTotal(cost);
        }
        
        this.lstTipoEmpaque = this.em.createQuery("SELECT t FROM TipoEmpaque t WHERE t.baja=false ORDER BY t.descripcion ", TipoEmpaque.class).getResultList();
        this.collapsed = false;
        PrimeFaces.current().executeScript("if (PF('wdatos').cfg.collapsed) { PF('wdatos').toggle(); }");
    }
    
    public void enviar_paquete(){
        ShipmentWrapper sw = new ShipmentWrapper();
        Gson gson = new Gson();
        String requestBody = "";
        try{                        
            this.shipment.setPackages(this.lstPack);
            sw.setShipment(this.shipment);
            HttpClient httpClient = HttpClient.newHttpClient();
            String url = this.servicio.getUrlApi()+"shipments";
            requestBody = gson.toJson(sw);
            HttpRequest request = HttpRequest.newBuilder()
                .uri(new URI(url))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + this.token.getAccess_token())
                .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() == 200 || response.statusCode() == 201) {
                String result = response.body();
                ShipmentResponse sr = new ShipmentResponse();
                sr = gson.fromJson(result, ShipmentResponse.class);
                
                /**
                 * * Se asegura el paquete en caso de que esté marcado *
                 */
                if (this.pack.getPackage_protected()) {
                    ProtectRequest pr = new ProtectRequest();
                    Protect pro = new Protect();
                    pro.setDeclared_value(String.valueOf(this.pack.getDeclared_value()));
                    pr.setProtect(pro);
                    pr.setShipment_id(this.shipment.getRate_id());
                    requestBody = gson.toJson(pr);
                    httpClient = HttpClient.newHttpClient();
                    url = this.servicio.getUrlApi() + "shipments/" + this.rate.getId() + "/protect";
                    request = HttpRequest.newBuilder()
                            .uri(new URI(url))
                            .header("Content-Type", "application/json")
                            .header("Authorization", "Bearer " + this.token.getAccess_token())
                            .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                            .build();
                    response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
                    if (response.statusCode() == 200 || response.statusCode() == 201) {
                        result = response.body();
                        ProtectionResponse proRes = new ProtectionResponse();
                        proRes = gson.fromJson(result, ProtectionResponse.class);
                    } else {
                        FacesUtil.addErrorMessage(null, "No se pudo cotizar el envío", "");
                        LOG.log(Level.INFO, "Status Code: " + String.valueOf(response.statusCode()));
                    }
                }
            }else{
                String result = response.body();
                RespuestaError err = gson.fromJson(result, RespuestaError.class);
                FacesUtil.addErrorMessage(null, err.getErrors(), "");
                LOG.log(Level.INFO,"Status Code: "+ String.valueOf(response.statusCode()));
            }
        }catch (Exception ex) {
            LOG.log(Level.SEVERE, "No se pudo calcular el envío");
            LOG.log(Level.SEVERE, ex.getMessage());
        }
    }
    
    public void proteger_envio(){
        if(this.pack.getPackage_protected()){
            this.valorSos = porcentaje * this.pack.getDeclared_value().doubleValue();
            //this.rate.setTotal(this.rate.getTotal() + this.valorSos);
        }else{
            this.valorSos = porcentaje * this.pack.getDeclared_value().doubleValue();
            //this.rate.setTotal(this.rate.getTotal() - this.valorSos);
            this.valorSos = 0d;
        }
    }
    
    public boolean isTokenValid(long createdAt, long expiresIn) {
        // Obtenemos el timestamp actual en segundos
        long now = Instant.now().getEpochSecond();        
        // Calculamos el momento de expiración
        long expirationTime = createdAt + expiresIn;        
        // Comparamos el momento de expiración con la hora actual
        return expirationTime > now;
    }
    
    public List<TipoEmpaque> completeTipoEmpaque(String query) {
        String lowerCaseQuery = query.toLowerCase();

        // Filter the list based on the user's query
        return lstTipoEmpaque.stream()
                .filter(te -> te.getDescripcion().toLowerCase().contains(lowerCaseQuery))
                .collect(Collectors.toList());
    }
}
