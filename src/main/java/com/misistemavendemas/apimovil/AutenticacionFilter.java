package com.misistemavendemas.apimovil;

import com.auth0.jwt.interfaces.DecodedJWT;
import com.misistemavendemas.entities.Usuario;
import java.io.IOException;
import jakarta.annotation.Priority;
import jakarta.enterprise.inject.spi.CDI;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.ext.Provider;

/**
 * Exige "Authorization: Bearer <token de acceso>" en los recursos marcados con @Seguro.
 * Valida firma/emisor/audiencia/vigencia y luego confirma EN LA BASE que el usuario sigue activo
 * y que la suscripción de su empresa permite el acceso (así una baja surte efecto de inmediato).
 */
@Provider
@Seguro
@Priority(Priorities.AUTHENTICATION)
public class AutenticacionFilter implements ContainerRequestFilter {

    public static final String PROP_USUARIO = "amx.usuario";

    @Override
    public void filter(ContainerRequestContext rc) throws IOException {
        String h = rc.getHeaderString("Authorization");
        if (h == null || !h.regionMatches(true, 0, "Bearer ", 0, 7) || h.length() > 2000) {
            rc.abortWith(noAutorizado());
            return;
        }
        DecodedJWT jwt = TokensJwt.verificar(h.substring(7).trim());
        if (jwt == null) {
            rc.abortWith(noAutorizado());
            return;
        }
        Usuario u;
        try {
            u = CDI.current().select(ApiSesionService.class).get()
                    .usuarioActivo(Integer.parseInt(jwt.getSubject()), jwt.getClaim("emp").asInt());
        } catch (NumberFormatException e) {
            u = null;
        }
        if (u == null) {
            rc.abortWith(noAutorizado());
            return;
        }
        rc.setProperty(PROP_USUARIO, u);
    }

    private static jakarta.ws.rs.core.Response noAutorizado() {
        return Respuestas.error(401, "no_autorizado", "Sesión no válida o expirada");
    }
}
