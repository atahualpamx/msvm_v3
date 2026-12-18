package com.misistemavendemas.auditoria;

import com.misistemavendemas.entities.Usuario;
import jakarta.faces.context.FacesContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

/**
 * Obtiene quién y desde dónde se hace una operación, a partir de la petición actual.
 * Si no hay petición (un hilo de fondo) devuelve null y la bitácora se guarda sin usuario/IP.
 */
public final class ContextoAuditoria {

    private ContextoAuditoria() {
    }

    public static Usuario usuarioActual() {
        try {
            FacesContext fc = FacesContext.getCurrentInstance();
            if (fc == null) {
                return null;
            }
            HttpSession s = (HttpSession) fc.getExternalContext().getSession(false);
            return s == null ? null : (Usuario) s.getAttribute("amxUsr");
        } catch (Exception ex) {
            return null;
        }
    }

    public static String ipActual() {
        try {
            FacesContext fc = FacesContext.getCurrentInstance();
            if (fc == null) {
                return null;
            }
            return ip((HttpServletRequest) fc.getExternalContext().getRequest());
        } catch (Exception ex) {
            return null;
        }
    }

    /**
     * IP del cliente. Detrás de Nginx en el mismo servidor, getRemoteAddr() es siempre 127.0.0.1,
     * así que SOLO en ese caso se confía en X-Real-IP / X-Forwarded-For (los pone Nginx). Si alguien
     * llega directo a Payara, esas cabeceras se ignoran porque se podrían falsificar.
     */
    public static String ip(HttpServletRequest req) {
        if (req == null) {
            return null;
        }
        String remota = req.getRemoteAddr();
        if (remota != null && (remota.equals("127.0.0.1") || remota.equals("0:0:0:0:0:0:0:1") || remota.equals("::1"))) {
            String real = req.getHeader("X-Real-IP");
            if (real != null && !real.trim().isEmpty()) {
                return real.trim();
            }
            String xff = req.getHeader("X-Forwarded-For");
            if (xff != null && !xff.trim().isEmpty()) {
                String[] partes = xff.split(",");
                return partes[partes.length - 1].trim();   // el último salto lo agregó Nginx
            }
        }
        return remota;
    }
}
