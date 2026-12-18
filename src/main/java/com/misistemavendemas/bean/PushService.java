package com.misistemavendemas.bean;

import com.misistemavendemas.entities.Usuario;
import java.util.logging.Level;
import java.util.logging.Logger;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.omnifaces.cdi.Push;
import org.omnifaces.cdi.PushContext;

/**
 * Envío de notificaciones por el socket (OmniFaces) entre tiendas.
 * Es de aplicación (no de sesión) para poder usarse desde el REST de notificaciones sin crear una sesión HTTP por llamada,
 * y concentra las reglas: un usuario solo puede avisar a tiendas de SU empresa.
 */
@ApplicationScoped
public class PushService {

    private static final Logger LOG = Logger.getLogger(PushService.class.getName());
    public static final int MAX_MENSAJE = 200;
    /** Mensajes reservados del sistema: solo los puede enviar el servidor, no un usuario. */
    private static final String RESERVADO_PAGO = "PAGO_POINT_COMPLETADO";

    @PersistenceContext(unitName = "amx-corePU")
    private EntityManager em;
    @Inject
    @Push(channel = "mychannel")
    private PushContext canal;

    /** Aviso iniciado por un usuario autenticado: la tienda destino debe ser de su empresa. */
    public boolean enviarDeUsuario(Usuario emisor, int idTienda, String mensaje) {
        String m = limpiar(mensaje);
        if (emisor == null || emisor.getIdEmpresa() == null || m == null || RESERVADO_PAGO.equalsIgnoreCase(m)) {
            return false;
        }
        Long n = em.createQuery("SELECT COUNT(t) FROM Tienda t WHERE t.idTienda = :id AND t.idEmpresa = :e "
                + "AND (t.baja = false OR t.baja IS NULL)", Long.class)
                .setParameter("id", idTienda).setParameter("e", emisor.getIdEmpresa()).getSingleResult();
        if (n == null || n == 0) {
            LOG.log(Level.WARNING, "Aviso rechazado: usuario {0} intentó notificar a la tienda {1} que no es de su empresa",
                    new Object[]{emisor.getIdUsuario(), idTienda});
            return false;
        }
        canal.send(m, idTienda);
        return true;
    }

    /** Aviso de un sistema de confianza (REST con secreto, webhooks). */
    public void enviarDeSistema(int idTienda, String mensaje) {
        String m = limpiar(mensaje);
        if (m != null) {
            canal.send(m, idTienda);
        }
    }

    static String limpiar(String s) {
        if (s == null) {
            return null;
        }
        String t = s.replaceAll("[\\p{Cntrl}&&[^\\n]]", "").trim();
        if (t.isEmpty()) {
            return null;
        }
        return t.length() > MAX_MENSAJE ? t.substring(0, MAX_MENSAJE) : t;
    }
}
