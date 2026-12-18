package com.misistemavendemas.apimovil;

import com.misistemavendemas.entities.Usuario;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Pattern;
import jakarta.ejb.Asynchronous;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

/**
 * Notificaciones push a la app móvil: registro de dispositivos, preferencias por dispositivo y avisos de
 * venta y de apertura/cierre de corte. Solo se notifica a usuarios de la misma empresa que tienen acceso a la tienda
 * (administradores o empleados asignados a ella) y que no apagaron ese tipo de aviso.
 */
@Stateless
public class ApiPushService {

    private static final Logger LOG = Logger.getLogger(ApiPushService.class.getName());
    private static final Pattern TOKEN = Pattern.compile("^[A-Za-z0-9:_\\-]{20,255}$");
    private static final int MAX_DISPOSITIVOS = 5;

    @PersistenceContext(unitName = "amx-corePU")
    private EntityManager em;

    // ------------------------------------------------------------------ dispositivos y preferencias

    public void registrar(Usuario u, String token, String dispositivo) {
        validar(token);
        String disp = dispositivo == null ? null : dispositivo.replaceAll("[\\p{Cntrl}]", "").trim();
        if (disp != null && disp.length() > 100) {
            disp = disp.substring(0, 100);
        }
        // Si el token pasa a otro usuario, las preferencias vuelven a su valor predeterminado (el orden de las asignaciones importa)
        em.createNativeQuery("INSERT INTO ApiDispositivoPush (idUsuario, tokenFcm, dispositivo, notifVenta, notifCorte, creado, actualizado) "
                + "VALUES (?, ?, ?, 1, 1, NOW(), NOW()) ON DUPLICATE KEY UPDATE "
                + "notifVenta = IF(idUsuario = VALUES(idUsuario), notifVenta, 1), "
                + "notifCorte = IF(idUsuario = VALUES(idUsuario), notifCorte, 1), "
                + "idUsuario = VALUES(idUsuario), dispositivo = VALUES(dispositivo), actualizado = NOW()")
                .setParameter(1, u.getIdUsuario()).setParameter(2, token).setParameter(3, disp).executeUpdate();
        // Se conservan los 5 más recientes por usuario
        em.createNativeQuery("DELETE FROM ApiDispositivoPush WHERE idUsuario = ? AND idDispositivoPush NOT IN ("
                + "SELECT idDispositivoPush FROM (SELECT idDispositivoPush FROM ApiDispositivoPush WHERE idUsuario = ? "
                + "ORDER BY actualizado DESC, idDispositivoPush DESC LIMIT " + MAX_DISPOSITIVOS + ") x)")
                .setParameter(1, u.getIdUsuario()).setParameter(2, u.getIdUsuario()).executeUpdate();
    }

    public void baja(Usuario u, String token) {
        validar(token);
        em.createNativeQuery("DELETE FROM ApiDispositivoPush WHERE tokenFcm = ? AND idUsuario = ?")
                .setParameter(1, token).setParameter(2, u.getIdUsuario()).executeUpdate();
    }

    public Map<String, Object> preferencias(Usuario u, String token) {
        validar(token);
        List<?> l = em.createNativeQuery("SELECT notifVenta, notifCorte FROM ApiDispositivoPush WHERE tokenFcm = ? AND idUsuario = ?")
                .setParameter(1, token).setParameter(2, u.getIdUsuario()).getResultList();
        Map<String, Object> m = new LinkedHashMap<>();
        boolean registrado = !l.isEmpty();
        Object[] f = registrado ? (Object[]) l.get(0) : null;
        m.put("registrado", registrado);
        m.put("venta", f == null || bit(f[0]));
        m.put("corte", f == null || bit(f[1]));
        m.put("disponible", FcmCliente.configurado());
        return m;
    }

    public Map<String, Object> guardarPreferencias(Usuario u, String token, Boolean venta, Boolean corte) {
        validar(token);
        if (venta != null) {
            em.createNativeQuery("UPDATE ApiDispositivoPush SET notifVenta = ? WHERE tokenFcm = ? AND idUsuario = ?")
                    .setParameter(1, venta ? 1 : 0).setParameter(2, token).setParameter(3, u.getIdUsuario()).executeUpdate();
        }
        if (corte != null) {
            em.createNativeQuery("UPDATE ApiDispositivoPush SET notifCorte = ? WHERE tokenFcm = ? AND idUsuario = ?")
                    .setParameter(1, corte ? 1 : 0).setParameter(2, token).setParameter(3, u.getIdUsuario()).executeUpdate();
        }
        return preferencias(u, token);
    }

    // ------------------------------------------------------------------ avisos (asíncronos: nunca retrasan ni rompen la venta)

    @Asynchronous
    public void avisarVenta(int idEmpresa, int idTienda, String tienda, double total, int numnota) {
        notificar(idEmpresa, idTienda, true, "Venta · " + limpio(tienda),
                "Se realizó venta por " + dinero(total) + ", nota #" + String.valueOf(numnota) , "venta");
    }

    @Asynchronous
    public void avisarCorteAbierto(int idEmpresa, int idTienda, String tienda, String usuario, double efectivoInicial) {
        notificar(idEmpresa, idTienda, false, "Corte abierto · " + limpio(tienda),
                limpio(usuario) + " abrió el corte con " + dinero(efectivoInicial) + " de efectivo inicial", "corte_abierto");
    }

    @Asynchronous
    public void avisarCorteCerrado(int idEmpresa, int idTienda, String tienda, String usuario, double venta, double diferencia) {
        notificar(idEmpresa, idTienda, false, "Corte cerrado · " + limpio(tienda),
                limpio(usuario) + " cerró el corte · venta " + dinero(venta) + " · diferencia de efectivo " + dinero(diferencia), "corte_cerrado");
    }

    /** Aviso de pedido de Mercado Libre: no pertenece a una tienda, así que llega a los administradores de la empresa (preferencia "venta"). */
    @Asynchronous
    public void avisarPedidoMercadoLibre(int idEmpresa, String titulo, String cuerpo) {
        notificar(idEmpresa, 0, true, limpio(titulo), limpio(cuerpo), "pedido_ml");
    }

    private void notificar(int idEmpresa, int idTienda, boolean esVenta, String titulo, String cuerpo, String tipo) {
        try {
            if (!ApiConfig.habilitada() || !FcmCliente.configurado()) {
                return;
            }
            jakarta.persistence.TypedQuery<Integer> q = em.createQuery("SELECT u.idUsuario FROM Usuario u WHERE u.idEmpresa.idEmpresa = :e AND u.baja = false "
                    + "AND (u.super1 = false OR u.super1 IS NULL) AND (u.admin = true"
                    + (idTienda > 0 ? " OR EXISTS (SELECT et.idEmpleadoTienda FROM EmpleadoTienda et WHERE et.idEmpleado = u.idEmpleado "
                    + "AND et.idTienda.idTienda = :t AND et.baja = false)" : "") + ")", Integer.class)
                    .setParameter("e", idEmpresa);
            if (idTienda > 0) {
                q.setParameter("t", idTienda);
            }
            List<Integer> ids = q.getResultList();
            if (ids.isEmpty()) {
                return;
            }
            StringBuilder in = new StringBuilder();
            for (Integer id : ids) {
                in.append(in.length() == 0 ? "" : ",").append(id.intValue());
            }
            @SuppressWarnings("unchecked")
            List<String> tokens = em.createNativeQuery("SELECT tokenFcm FROM ApiDispositivoPush WHERE idUsuario IN (" + in + ") AND "
                    + (esVenta ? "notifVenta" : "notifCorte") + " = 1").getResultList();
            Map<String, String> datos = new LinkedHashMap<>();
            datos.put("tipo", tipo);
            datos.put("idTienda", String.valueOf(idTienda));
            List<String> invalidos = new ArrayList<>();
            for (String t : tokens) {
                if (FcmCliente.enviar(t, titulo, cuerpo, datos) == FcmCliente.Resultado.TOKEN_INVALIDO) {
                    invalidos.add(t);
                }
            }
            for (String t : invalidos) {   // el teléfono ya no existe / desinstaló la app
                em.createNativeQuery("DELETE FROM ApiDispositivoPush WHERE tokenFcm = ?").setParameter(1, t).executeUpdate();
            }
        } catch (Exception e) {
            LOG.log(Level.WARNING, "No se pudieron enviar las notificaciones: {0}", e.toString());
        }
    }

    // ------------------------------------------------------------------ utilidades

    private static void validar(String token) {
        if (token == null || !TOKEN.matcher(token).matches()) {
            throw new ApiException(400, "token_invalido", "Token de notificaciones inválido");
        }
    }

    private static boolean bit(Object o) {
        if (o instanceof Boolean) {
            return (Boolean) o;
        }
        if (o instanceof Number) {
            return ((Number) o).intValue() != 0;
        }
        if (o instanceof byte[]) {
            byte[] a = (byte[]) o;
            return a.length > 0 && a[a.length - 1] != 0;
        }
        return o != null;
    }

    private static String dinero(double v) {
        return String.format(new Locale("es", "MX"), "$%,.2f", v);
    }

    private static String limpio(String s) {
        if (s == null) {
            return "";
        }
        String t = s.replaceAll("[\\p{Cntrl}]", " ").trim();
        return t.length() > 60 ? t.substring(0, 60) : t;
    }
}
