package com.misistemavendemas.api;

import com.google.gson.Gson;
import com.misistemavendemas.clases.ApiRespuesta;
import com.misistemavendemas.clases.PcConfiguracion;
import com.misistemavendemas.entities.Tienda;
import com.misistemavendemas.entities.TiendaDispositivo;
import com.misistemavendemas.util.ApiKeyGenerator;
import java.util.logging.Level;
import java.util.logging.Logger;
import jakarta.annotation.Resource;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.Path;
import jakarta.enterprise.context.RequestScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.NoResultException;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import jakarta.transaction.UserTransaction;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.core.MediaType;

/**
 * REST Web Service
 *
 * @author UsuarioSG
 */
@Path("api/configurar")
@RequestScoped
public class ConfigurationApi {

    private static final Logger LOG = Logger.getLogger(ApiKey.class.getCanonicalName());
    @PersistenceContext(unitName = "amx-corePU")
    private EntityManager em;
    @Resource
    private UserTransaction uTx;

    /**
     * Creates a new instance of ApiKey
     */
    public ConfigurationApi() {
    }

    @POST
    @Path("createApiKey")
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public String postCreateApiKey(String datos, @jakarta.ws.rs.HeaderParam("X-AMX-Enroll-Token") String enrollToken) {
        ApiRespuesta resp = new ApiRespuesta();
        Gson gson = new Gson();

        // Código de emparejamiento: si AMX_ENROLL_TOKEN está definido, el cliente debe enviarlo
        // en el encabezado X-AMX-Enroll-Token. Se recomienda definirlo siempre.
        String esperado = com.misistemavendemas.util.MyUtil.secreto("AMX_ENROLL_TOKEN", false);
        if (esperado == null) {
            LOG.log(Level.WARNING, "AMX_ENROLL_TOKEN no está definido: el registro de dispositivos queda abierto");
        } else if (!java.security.MessageDigest.isEqual(
                esperado.getBytes(java.nio.charset.StandardCharsets.UTF_8),
                (enrollToken == null ? "" : enrollToken).getBytes(java.nio.charset.StandardCharsets.UTF_8))) {
            resp.setExito(false);
            resp.setMensaje("No autorizado");
            return gson.toJson(resp);
        }

        try {
            // Convertir datos JSON a objeto
            PcConfiguracion config = gson.fromJson(datos, PcConfiguracion.class);
            LOG.log(Level.INFO, "Buscando tienda");
            Query query = em.createQuery("SELECT t FROM Tienda t WHERE t.nombre = :nombre AND t.idEmpresa.idEmpresa = :idEmpresa "
                    + "AND t.baja = false AND t.idEmpresa.baja = false", Tienda.class)
                    .setParameter("nombre", config.getNombreTienda())
                    .setParameter("idEmpresa", config.getIdEmpresa());
            
            Tienda tienda = null;
            
            if(query.getResultList().isEmpty()){
                resp.setExito(false);
                resp.setMensaje("Tienda inexistente, verificar el nombre");
                return gson.toJson(resp);
            }else{
                tienda = (Tienda) query.getSingleResult();
            }

            // Generar API key y verificar existencia en TiendaDispositivo
            LOG.log(Level.INFO, "Generando API KEY");
            String api = ApiKeyGenerator.generateApiKey(config.getMac()+config.getNombreTienda());
            TiendaDispositivo apiKeyExists = null;
            try{
                apiKeyExists = em.createQuery("SELECT d FROM TiendaDispositivo d WHERE d.printNodeApiKey = :api", TiendaDispositivo.class)
                    .setParameter("api", api)
                    .setMaxResults(1)
                    .getSingleResult();
            }catch(NoResultException e){
                apiKeyExists = null;
            }
            
            /* Se dan de baja los dispositivios actuales */
            uTx.begin();
            em.createQuery("UPDATE TiendaDispositivo t SET t.actual = false WHERE t.idTienda = :idTienda")
                    .setParameter("idTienda", tienda)
                    .executeUpdate();
                        
            if (apiKeyExists != null) {
                apiKeyExists.setActual(Boolean.TRUE);
                em.merge(apiKeyExists);
                em.flush();
                uTx.commit();
                resp.setExito(true);
                config.setApikey(apiKeyExists.getPrintNodeApiKey());
                config.setPcId(apiKeyExists.getComputadoraId());
                String jsonConfig = gson.toJson(config);
                resp.setMensaje(jsonConfig);
                return gson.toJson(resp);
            }
            
            //Se obtiene el id de la computadora (un número consecutivo)
            String consecutivo = "0";
            try{
                consecutivo = em.createQuery("SELECT c.computadoraId FROM TiendaDispositivo c ORDER BY c.computadoraId DESC", String.class)
                    .setMaxResults(1)
                    .getSingleResult();
            }catch(NoResultException e){
            }            
            long consId = Integer.parseInt(consecutivo)+1;
            
            
            // Guardar el nuevo dispositivo
            TiendaDispositivo td = new TiendaDispositivo();
            td.setBaja(Boolean.FALSE);
            td.setIdTienda(tienda);
            td.setComputadoraNombre(config.getPcName());
            td.setComputadoraId(String.format("%06d", consId));
            td.setActual(Boolean.TRUE);
            td.setPrintNodeApiKey(api);
            em.persist(td);
            em.flush();
            uTx.commit();

            resp.setExito(true);
            config.setApikey(api);
            config.setPcId(td.getComputadoraId());
            String jsonConfig = gson.toJson(config);
            resp.setMensaje(jsonConfig);
        } catch (Exception e) {
            LOG.log(Level.SEVERE, e.getMessage());
            resp.setExito(false);
            resp.setMensaje("No se pudo completar la solicitud");
        }

        return gson.toJson(resp);
    }

    @POST
    @Path("configurarImpresoraTicket")
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public String postConfigurarImpresoraTicket(String datos) {
        return postConfigurarImpresora(datos, "ticket");
    }

    @POST
    @Path("configurarImpresoraEtiqueta")
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public String postConfigurarImpresoraEtiqueta(String datos) {
        return postConfigurarImpresora(datos, "etiqueta");
    }

    private String postConfigurarImpresora(String datos, String tipoImpresora) {
        ApiRespuesta resp = new ApiRespuesta();
        Gson gson = new Gson();
        try {
            // Convertir datos JSON a objeto
            PcConfiguracion config = gson.fromJson(datos, PcConfiguracion.class);
            TiendaDispositivo td = (TiendaDispositivo) this.em.createQuery("SELECT td FROM TiendaDispositivo td WHERE td.computadoraId = :pcId "
                    + "AND td.idTienda.idEmpresa.idEmpresa = :idEmpresa", TiendaDispositivo.class)
                    .setParameter("pcId", config.getPcId())
                    .setParameter("idEmpresa", config.getIdEmpresa())
                    .setMaxResults(1)
                    .getSingleResult();

            if (tipoImpresora.equals("ticket") ? td.getImpresoraTicketId() != null : td.getImpresoraEtiquetaId() != null) {
                // Si ya tiene impresora configurada, asignamos los valores
                if ("ticket".equals(tipoImpresora)) {
                    if(td.getImpresoraTicketNombre().equals(config.getTicketPrintName())){
                        config.setTicketPrintId(td.getImpresoraTicketId());
                        config.setTicketPrintName(td.getImpresoraTicketNombre());
                    }else{
                        td.setImpresoraTicketNombre(config.getTicketPrintName());
                        uTx.begin();
                        em.merge(td);
                        em.flush();
                        uTx.commit();
                    }
                } else {
                    if(td.getImpresoraEtiquetaNombre().equals(config.getLabelPrintName())){
                        config.setLabelPrintId(td.getImpresoraEtiquetaId());
                        config.setLabelPrintName(td.getImpresoraEtiquetaNombre());
                    }else{
                        td.setImpresoraEtiquetaNombre(config.getLabelPrintName());
                        uTx.begin();
                        em.merge(td);
                        em.flush();
                        uTx.commit();
                    }
                }                    
                String jsonConfig = gson.toJson(config);
                resp.setExito(true);
                resp.setMensaje(jsonConfig);
            } else {
                // Generamos el ID consecutivo de la impresora
                String consecutivo = obtenerConsecutivoImpresora();
                long consId = Integer.parseInt(consecutivo) + 1;
                String nuevoId = String.format("%06d", consId);

                if ("ticket".equals(tipoImpresora)) {
                    td.setImpresoraTicketId(nuevoId);
                    td.setImpresoraTicketNombre(config.getTicketPrintName());
                } else {
                    td.setImpresoraEtiquetaId(nuevoId);
                    td.setImpresoraEtiquetaNombre(config.getLabelPrintName());
                }

                // Actualizamos la base de datos
                uTx.begin();
                em.merge(td);
                em.flush();
                uTx.commit();

                // Asignamos la configuración final
                if ("ticket".equals(tipoImpresora)) {
                    config.setTicketPrintId(td.getImpresoraTicketId());
                    config.setTicketPrintName(td.getImpresoraTicketNombre());
                } else {
                    config.setLabelPrintId(td.getImpresoraEtiquetaId());
                    config.setLabelPrintName(td.getImpresoraEtiquetaNombre());
                }
                String jsonConfig = gson.toJson(config);
                resp.setMensaje(jsonConfig);
                resp.setExito(true);
            }

        } catch (Exception e) {
            resp.setExito(false);
            LOG.log(Level.SEVERE, e.getMessage());
            resp.setMensaje("Error: " + "No se pudo generar el ID de la impresora");
        }
        return gson.toJson(resp);
    }

    private String obtenerConsecutivoImpresora() {
        String consecutivo = "0";
        try{
            consecutivo = (String) em.createNativeQuery("SELECT * FROM (SELECT td.impresoraTicketId as printId FROM TiendaDispositivo td "
                + "UNION select td.impresoraEtiquetaId as printId FROM TiendaDispositivo td) "
                + "AS list WHERE printId IS NOT NULL "
                + "ORDER BY printId DESC")
                .setMaxResults(1)
                .getSingleResult();
        }catch(NoResultException e){}                    
        return consecutivo;
    }

}
