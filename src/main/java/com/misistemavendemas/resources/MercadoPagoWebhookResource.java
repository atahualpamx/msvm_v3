package com.misistemavendemas.resources;

import java.util.Map;
import javax.ws.rs.*;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;
import javax.transaction.Transactional;
import javax.inject.Inject;
import org.omnifaces.cdi.Push;
import org.omnifaces.cdi.PushContext;

@Path("/webhooks")
public class MercadoPagoWebhookResource {

    @PersistenceContext(unitName = "amx-corePU")
    private EntityManager em;
    @Inject
    @Push(channel = "mychannel")
    private PushContext pushChannel;

    @POST
    @Path("/pago")
    @Consumes(MediaType.APPLICATION_JSON)
    @Transactional
    public Response recibirNotificacion(Map<String, Object> payload) {
        String action = (String) payload.get("action");
        
        if ("payment.created".equals(action) || "payment.updated".equals(action)) {
            Map<String, Object> data = (Map<String, Object>) payload.get("data");
            String paymentId = String.valueOf(data.get("id"));

            // 1. Consultar el pago a https://api.mercadopago.com/v1/payments/{paymentId}
            // 2. Extraer external_reference (idVentaActual) y el estatus (approved)
            // 3. Actualizar el registro en base de datos con EntityManager:
            //    Venta v = em.find(Venta.class, idVenta);
            //    v.setEstatusPago("APROBADO");
            //    em.merge(v);
        }

        return Response.ok().build();
    }
    
    public void recibirWebhookMercadoPago(String idTienda, String status) {
        if ("FINISHED".equalsIgnoreCase(status) || "CANCELED".equalsIgnoreCase(status)) {
            // Enviar mensaje por el socket que ya tienes definido en amxtemplate_venta.xhtml
            pushChannel.send("PAGO_POINT_COMPLETADO", idTienda);
        }
    }
}