package com.misistemavendemas.filter;

import com.misistemavendemas.auditoria.ContextoAuditoria;
import com.misistemavendemas.entities.Usuario;
import java.io.IOException;
import java.lang.reflect.Method;
import java.util.logging.Level;
import java.util.logging.Logger;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

/**
 * Pasa usuario, empresa e IP de la petición a la bitácora automática del core
 * (com.misistemavendemas.listener.AuditoriaContexto). Se invoca por reflexión a propósito: si el
 * core instalado es una versión anterior sin esa clase, la aplicación sigue funcionando y solo
 * se omite el contexto.
 */
@WebFilter(filterName = "AuditoriaContextoFilter", urlPatterns = {"/*"})
public class AuditoriaContextoFilter implements Filter {

    private static final Logger LOG = Logger.getLogger(AuditoriaContextoFilter.class.getName());
    private Method establecer;
    private Method limpiar;

    @Override
    public void init(jakarta.servlet.FilterConfig cfg) {
        try {
            Class<?> c = Class.forName("com.misistemavendemas.listener.AuditoriaContexto");
            establecer = c.getMethod("establecer", Integer.class, Integer.class, String.class);
            limpiar = c.getMethod("limpiar");
        } catch (Exception ex) {
            LOG.log(Level.INFO, "Core sin AuditoriaContexto: la bitácora automática no tendrá usuario/IP");
        }
    }

    @Override
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain)
            throws IOException, ServletException {
        boolean puesto = false;
        try {
            if (establecer != null && req instanceof HttpServletRequest) {
                HttpServletRequest r = (HttpServletRequest) req;
                HttpSession s = r.getSession(false);
                Usuario u = s == null ? null : (Usuario) s.getAttribute("amxUsr");
                if (u != null) {
                    Integer idEmpresa = u.getIdEmpresa() == null ? null : u.getIdEmpresa().getIdEmpresa();
                    establecer.invoke(null, u.getIdUsuario(), idEmpresa, ContextoAuditoria.ip(r));
                    puesto = true;
                }
            }
        } catch (Exception ex) {
            LOG.log(Level.FINE, "No se pudo establecer el contexto de auditoría", ex);
        }
        try {
            chain.doFilter(req, res);
        } finally {
            if (puesto) {
                try {
                    limpiar.invoke(null);
                } catch (Exception ex) {
                    // sin efecto
                }
            }
        }
    }

    @Override
    public void destroy() {
    }
}
