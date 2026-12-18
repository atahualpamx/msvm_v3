package com.misistemavendemas.api;

import com.google.gson.Gson;
import com.misistemavendemas.clases.ApiClass;
import com.misistemavendemas.clases.ApiRespuesta;
import com.misistemavendemas.entities.TiendaDispositivo;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.ws.rs.Consumes;
import javax.ws.rs.Produces;
import javax.ws.rs.Path;
import javax.enterprise.context.RequestScoped;
import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;
import javax.persistence.Query;
import javax.persistence.TypedQuery;
import javax.ws.rs.GET;
import javax.ws.rs.POST;
import javax.ws.rs.QueryParam;
import javax.ws.rs.core.MediaType;

/**
 * REST Web Service
 *
 * @author UsuarioSG
 */
@Path("verificaapi")
@RequestScoped
public class ApiKey {
    private static final Logger LOG = Logger.getLogger(ApiKey.class.getCanonicalName());
    @PersistenceContext(unitName = "amx-corePU")
    private EntityManager em;
    
    /**
     * Creates a new instance of ApiKey
     */
    public ApiKey() {
    }

    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public String postVerificarApi(String api) {
        String respuesta = "";
        ApiRespuesta resp = new ApiRespuesta();
        Gson gson = new Gson();
        try {
            ApiClass apik = gson.fromJson(api, ApiClass.class);
            Query query = this.em.createQuery("SELECT d FROM TiendaDispositivo d "
                    + "WHERE d.printNodeApiKey = :api "
                    + "AND d.baja = false AND d.actual = true "
                    + "AND d.computadoraId = :computadoraId");
            query.setParameter("api", apik.getApikey());
            query.setParameter("computadoraId", apik.getConf().getComputerId());
            if (query.getResultList().isEmpty()) {
                resp.setExito(false);
                resp.setMensaje("ApiKey y/o ID de computadora incorrectos");
                respuesta = gson.toJson(resp);
            } else {
                resp.setExito(true);
                resp.setMensaje("ApiKey y Computadora correctos");
                respuesta = gson.toJson(resp);
            }
        } catch (Exception ee) {
            resp.setExito(false);
            LOG.log(Level.WARNING, "Solicitud de verificación inválida", ee);
            resp.setMensaje("Solicitud inválida");
            respuesta = gson.toJson(resp);
        }

        return respuesta;
    }
    
    @GET
    @Produces(MediaType.APPLICATION_JSON)
    public String getVerificarApi(
            @QueryParam("api") String api,
            @QueryParam("computadoraId") String computadoraId) {
        String respuesta = "";
        ApiRespuesta resp = new ApiRespuesta();
        Gson gson = new Gson();

        final String QUERY = "SELECT d FROM TiendaDispositivo d "
                + "WHERE d.printNodeApiKey = :api "
                + "AND d.baja = false AND d.actual = true "
                + "AND d.computadoraId = :computadoraId";

        try {
            LOG.log(Level.FINE, "Verificación de API para la computadora {0}", computadoraId);

            TypedQuery<TiendaDispositivo> query = em.createQuery(QUERY, TiendaDispositivo.class);
            query.setParameter("api", api);
            query.setParameter("computadoraId", computadoraId);

            boolean existeDispositivo = !query.getResultList().isEmpty();

            if (existeDispositivo) {
                resp.setExito(true);
                resp.setMensaje("ApiKey y Computadora correctos");
            } else {
                resp.setExito(false);
                resp.setMensaje("ApiKey y/o ID de computadora incorrectos");
            }
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error al verificar la API: {0}", e.getMessage());
            resp.setExito(false);
            resp.setMensaje("Ocurrió un error al procesar la solicitud");
        }

        respuesta = gson.toJson(resp);
        return respuesta;
    }
}