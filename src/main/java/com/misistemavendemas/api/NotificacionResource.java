
package com.misistemavendemas.api;

import com.misistemavendemas.bean.PushService;
import javax.inject.Inject;
import javax.ws.rs.Consumes;
import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import com.misistemavendemas.clases.NotificacionPayload;

/**
 * REST Web Service
 *
 * @author AtahualpaCreativo
 */
@Path("/notificaciones")
public class NotificacionResource {
    @Inject
    private PushService pushService;
    
    @POST
    @Path("/nueva")
    @Consumes(MediaType.APPLICATION_JSON)
    public Response recibirNotificacion(NotificacionPayload payload,
            @javax.ws.rs.HeaderParam("X-AMX-Secret") String secretoRecibido) {
        String esperado = com.misistemavendemas.util.MyUtil.secreto("AMX_NOTIFY_SECRET", false);
        if (esperado == null) {
            return Response.status(Response.Status.SERVICE_UNAVAILABLE).build();
        }
        if (!java.security.MessageDigest.isEqual(
                esperado.getBytes(java.nio.charset.StandardCharsets.UTF_8),
                (secretoRecibido == null ? "" : secretoRecibido).getBytes(java.nio.charset.StandardCharsets.UTF_8))) {
            return Response.status(Response.Status.UNAUTHORIZED).build();
        }
        try {
            pushService.enviarDeSistema(payload.getIdTienda(), payload.getMensaje());

            return Response.ok("Notificación procesada con éxito").build();
        } catch (Exception e) {
            // Maneja cualquier error y devuelve un estado de error
            return Response.serverError().entity("Error al procesar la notificación").build();
        }
    }
}