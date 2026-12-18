package com.misistemavendemas.apimovil;

import java.io.IOException;
import jakarta.annotation.Priority;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.container.ContainerResponseContext;
import jakarta.ws.rs.container.ContainerResponseFilter;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.ext.Provider;

/**
 * Para todo /resources/v1/*: API apagado/sin secreto → 503; exige HTTPS; y en las respuestas
 * agrega Cache-Control: no-store y cabeceras de seguridad. No toca los demás recursos del sistema.
 */
@Provider
@Priority(Priorities.AUTHENTICATION - 100)
public class ApiGlobalFilter implements ContainerRequestFilter, ContainerResponseFilter {

    @Context
    private HttpServletRequest servlet;

    private static boolean esApi(String ruta) {
        return ruta != null && (ruta.startsWith("v1/") || ruta.equals("v1"));
    }

    @Override
    public void filter(ContainerRequestContext rc) throws IOException {
        if (!esApi(rc.getUriInfo().getPath())) {
            return;
        }
        if (!ApiConfig.habilitada() || !ApiConfig.secretoConfigurado()) {
            rc.abortWith(Respuestas.error(503, "no_disponible", "Servicio no disponible"));
            return;
        }
        if (!ApiConfig.permitirHttp() && !esSeguro(servlet)) {
            rc.abortWith(Respuestas.error(403, "https_requerido", "Se requiere HTTPS"));
        }
    }

    @Override
    public void filter(ContainerRequestContext rq, ContainerResponseContext rs) throws IOException {
        if (!esApi(rq.getUriInfo().getPath())) {
            return;
        }
        rs.getHeaders().putSingle("Cache-Control", "no-store");
        rs.getHeaders().putSingle("Pragma", "no-cache");
        rs.getHeaders().putSingle("X-Content-Type-Options", "nosniff");
        rs.getHeaders().putSingle("Strict-Transport-Security", "max-age=31536000");
    }

    /** HTTPS directo, o detrás del Nginx local que indica X-Forwarded-Proto (solo se confía si la conexión es del propio servidor). */
    static boolean esSeguro(HttpServletRequest r) {
        if (r == null) {
            return false;
        }
        if (r.isSecure()) {
            return true;
        }
        String remota = r.getRemoteAddr();
        boolean local = "127.0.0.1".equals(remota) || "0:0:0:0:0:0:0:1".equals(remota) || "::1".equals(remota);
        return local && "https".equalsIgnoreCase(r.getHeader("X-Forwarded-Proto"));
    }
}
