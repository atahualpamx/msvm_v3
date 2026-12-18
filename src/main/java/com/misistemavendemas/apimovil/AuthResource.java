package com.misistemavendemas.apimovil;

import com.misistemavendemas.auditoria.ContextoAuditoria;
import com.misistemavendemas.entities.Usuario;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

/** Autenticación del API móvil: /resources/v1/auth/{login,refresh,logout}. */
@Path("v1/auth")
@RequestScoped
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class AuthResource {

    public static class LoginIn {
        public Integer empresa;
        public String usuario;
        public String password;
        public String dispositivo;
    }

    public static class RefreshIn {
        public String refreshToken;
        public String dispositivo;
    }

    @Context
    private HttpServletRequest servlet;
    @Context
    private ContainerRequestContext rc;
    @Inject
    private ApiSesionService sesion;

    private String ip() {
        String ip = ContextoAuditoria.ip(servlet);
        return ip == null ? "desconocida" : ip;
    }

    @POST
    @Path("login")
    public Response login(String cuerpo) {
        return MovilResource.ejecutar(() -> {
            LoginIn in = Respuestas.leer(cuerpo, LoginIn.class);
            return sesion.login(in.empresa, in.usuario, in.password, in.dispositivo, ip());
        });
    }

    @POST
    @Path("refresh")
    public Response refresh(String cuerpo) {
        return MovilResource.ejecutar(() -> {
            RefreshIn in = Respuestas.leer(cuerpo, RefreshIn.class);
            return sesion.renovar(in.refreshToken, in.dispositivo, ip());
        });
    }

    @POST
    @Path("logout")
    @Seguro
    public Response logout(String cuerpo) {
        return MovilResource.ejecutar(() -> {
            RefreshIn in = Respuestas.leer(cuerpo, RefreshIn.class);
            sesion.cerrarSesion(in.refreshToken, (Usuario) rc.getProperty(AutenticacionFilter.PROP_USUARIO));
            return java.util.Collections.singletonMap("ok", true);
        });
    }
}
