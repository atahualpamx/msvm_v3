package com.misistemavendemas.mercadolibre;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.misistemavendemas.entities.Usuario;
import java.net.URI;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.enterprise.context.RequestScoped;
import javax.inject.Inject;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import javax.ws.rs.Consumes;
import javax.ws.rs.GET;
import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.QueryParam;
import javax.ws.rs.core.Context;
import javax.ws.rs.core.Response;

/**
 * Puntos de entrada de Mercado Libre (fuera de /v1, no requieren el token del API móvil):
 *   POST /resources/ml/notificaciones   webhook de Mercado Libre (orders_v2)
 *   GET  /resources/ml/callback         retorno del OAuth (el navegador del administrador, con su sesión)
 */
@Path("ml")
@RequestScoped
public class MlResource {

    private static final Logger LOG = Logger.getLogger(MlResource.class.getName());
    private static final int MAX_CUERPO = 4096;
    static final String ATTR_NONCE = "mlNonce";

    @Context
    private HttpServletRequest servlet;
    @Inject
    private MlService servicio;

    /** Responde 200 de inmediato (Mercado Libre exige menos de 500 ms); el trabajo real corre en segundo plano. */
    @POST
    @Path("notificaciones")
    @Consumes("*/*")
    public Response notificacion(String cuerpo) {
        try {
            if (cuerpo == null || cuerpo.length() > MAX_CUERPO) {
                return Response.status(400).build();
            }
            JsonObject j = new JsonParser().parse(cuerpo).getAsJsonObject();
            String topic = j.has("topic") ? j.get("topic").getAsString() : null;
            String resource = j.has("resource") ? j.get("resource").getAsString() : null;
            long user = j.has("user_id") ? j.get("user_id").getAsLong() : 0;
            String app = j.has("application_id") && !j.get("application_id").isJsonNull() ? j.get("application_id").getAsString() : null;
            if (topic == null || resource == null || user <= 0) {
                return Response.status(400).build();
            }
            servicio.procesarNotificacion(topic, resource, user, app);
        } catch (Exception e) {
            LOG.log(Level.FINE, "Notificación de Mercado Libre mal formada", e);
            return Response.status(400).build();
        }
        return Response.ok().build();
    }

    @GET
    @Path("callback")
    public Response callback(@QueryParam("code") String code, @QueryParam("state") String state,
            @QueryParam("error") String error) {
        String destino = servlet.getContextPath() + "/faces/administracion/empresa.xhtml?ml=";
        HttpSession s = servlet.getSession(false);
        Usuario u = s == null ? null : (Usuario) s.getAttribute("amxUsr");
        String nonce = s == null ? null : (String) s.getAttribute(ATTR_NONCE);
        if (s != null) {
            s.removeAttribute(ATTR_NONCE);   // un solo uso
        }
        if (u == null) {
            return Response.seeOther(URI.create(servlet.getContextPath() + "/")).build();
        }
        if (error != null || code == null || state == null) {
            return Response.seeOther(URI.create(destino + "cancelado")).build();
        }
        try {
            int empresa = servicio.empresaDelState(state, nonce);
            // Solo el administrador de esa empresa (o el super usuario) puede conectarla
            boolean permitido = Boolean.TRUE.equals(u.getSuper1())
                    || (Boolean.TRUE.equals(u.getAdmin()) && u.getIdEmpresa() != null && u.getIdEmpresa().getIdEmpresa() == empresa);
            if (!permitido) {
                return Response.seeOther(URI.create(destino + "denegado")).build();
            }
            servicio.conectar(code, state, nonce, u.getIdUsuario());
            return Response.seeOther(URI.create(destino + "ok")).build();
        } catch (IllegalArgumentException e) {
            LOG.log(Level.WARNING, "Conexión con Mercado Libre rechazada: {0}", e.getMessage());
            return Response.seeOther(URI.create(destino + "error")).build();
        } catch (Exception e) {
            LOG.log(Level.WARNING, "Error al conectar Mercado Libre: {0}", e.toString());
            return Response.seeOther(URI.create(destino + "error")).build();
        }
    }
}
