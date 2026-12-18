package com.misistemavendemas.filter;

import com.misistemavendemas.entities.Usuario;
import java.io.IOException;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/**
 * Control de acceso central para todas las páginas JSF (/faces/*).
 *
 * - Solo son públicas: login, login de administración, índice, visor de catálogo, página de error y recursos JSF.
 * - Cualquier otra página exige una sesión con el usuario autenticado (atributo "amxUsr").
 * - Las páginas de /faces/admin/* exigen además que el usuario sea superusuario.
 *
 * Los permisos finos por perfil siguen aplicándose en los beans; este filtro es la primera barrera
 * y evita que alguien sin sesión (o sin ser superusuario) llegue a una pantalla escribiendo la URL.
 */
@WebFilter(filterName = "AuthFilter", urlPatterns = {"/faces/*"})
public class AuthFilter implements Filter {

    private static final Set<String> PUBLICAS = new HashSet<>(Arrays.asList(
            "", "/", "/index.xhtml", "/login.xhtml", "/admin/login.xhtml", "/visor.xhtml", "/error.xhtml", "/dynamic/catalogo.pdf"));

    @Override
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) req;
        HttpServletResponse response = (HttpServletResponse) res;

        String ruta = request.getPathInfo() == null ? "" : request.getPathInfo();
        if (PUBLICAS.contains(ruta) || ruta.startsWith("/jakarta.faces.resource/")) {
            chain.doFilter(req, res);
            return;
        }

        boolean esAdmin = ruta.startsWith("/admin/");
        HttpSession session = request.getSession(false);
        Object u = session == null ? null : session.getAttribute("amxUsr");

        if (!(u instanceof Usuario)) {
            redirigir(request, response, esAdmin ? "/faces/admin/login.xhtml" : "/faces/login.xhtml");
            return;
        }
        if (esAdmin && !Boolean.TRUE.equals(((Usuario) u).getSuper1())) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        chain.doFilter(req, res);
    }

    private void redirigir(HttpServletRequest request, HttpServletResponse response, String destino) throws IOException {
        String url = request.getContextPath() + destino;
        if ("partial/ajax".equals(request.getHeader("Faces-Request"))) {
            // Petición AJAX con la sesión vencida: JSF necesita una respuesta parcial de redirección
            response.setContentType("text/xml;charset=UTF-8");
            response.setHeader("Cache-Control", "no-cache");
            response.getWriter().printf("<?xml version=\"1.0\" encoding=\"UTF-8\"?><partial-response><redirect url=\"%s\"/></partial-response>", url);
        } else {
            response.sendRedirect(url);
        }
    }
}
