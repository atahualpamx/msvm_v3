package com.misistemavendemas.mercadolibre;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.misistemavendemas.apimovil.ApiPushService;
import com.misistemavendemas.util.EncryptDecryptUtil;
import com.misistemavendemas.util.MyUtil;
import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import jakarta.ejb.Asynchronous;
import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

/**
 * Integración con Mercado Libre (una cuenta de vendedor por empresa).
 * Etapa 1: conectar la cuenta (OAuth), recibir notificaciones de pedidos (orders_v2), guardarlos y avisar por push.
 */
@Stateless
public class MlService {

    private static final Logger LOG = Logger.getLogger(MlService.class.getName());
    private static final Pattern RECURSO = Pattern.compile("^/orders/(\\d{1,20})$");
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final long STATE_VIGENCIA_SEG = 600;
    private static final int MAX_DATOS = 200_000;

    @PersistenceContext(unitName = "amx-corePU")
    private EntityManager em;
    @EJB
    private ApiPushService push;

    // ------------------------------------------------------------------ conexión (OAuth)

    public static String nuevoNonce() {
        byte[] b = new byte[18];
        RANDOM.nextBytes(b);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(b);
    }

    /** URL de autorización de Mercado Libre. El state va firmado, caduca en 10 min y se liga al nonce de la sesión del navegador. */
    public String urlConexion(int idEmpresa, String nonce) {
        if (!MlConfig.disponible()) {
            throw new IllegalStateException("Mercado Libre no está configurado en el servidor (AMX_ML_REDIRECT_URI, AMX_CRYPTO_KEY)");
        }
        String appId = appId(idEmpresa);
        if (appId == null) {
            throw new IllegalStateException("Primero captura el App ID y el Secret de tu aplicación de Mercado Libre");
        }
        long exp = System.currentTimeMillis() / 1000 + STATE_VIGENCIA_SEG;
        String cuerpo = idEmpresa + "." + exp + "." + nonce;
        String state = cuerpo + "." + firmar(cuerpo);
        return MlConfig.AUTH_URL + "?response_type=code&client_id=" + URLEncoder.encode(appId, StandardCharsets.UTF_8)
                + "&redirect_uri=" + URLEncoder.encode(MlConfig.redirectUri(), StandardCharsets.UTF_8)
                + "&state=" + URLEncoder.encode(state, StandardCharsets.UTF_8);
    }

    /**
     * Valida el state y guarda la cuenta.
     * @return el id de la empresa conectada
     * @throws IllegalArgumentException si el state no es válido, caducó o no corresponde a la sesión
     */
    public int conectar(String code, String state, String nonceSesion, int idUsuario) {
        int idEmpresa = empresaDelState(state, nonceSesion);
        if (code == null || !code.matches("^[A-Za-z0-9_\\-]{10,200}$")) {
            throw new IllegalArgumentException("Código de autorización inválido");
        }
        try {
            String[] cred = credenciales(idEmpresa);
            if (cred == null) {
                throw new IllegalArgumentException("La empresa no tiene credenciales de Mercado Libre");
            }
            JsonObject t = MlCliente.intercambiarCodigo(cred[0], cred[1], code);
            long mlUser = t.get("user_id").getAsLong();
            // Una cuenta de Mercado Libre solo puede estar ligada a una empresa
            List<?> otra = em.createNativeQuery("SELECT idEmpresa FROM MercadoLibreCuenta WHERE mlUserId = ? AND idEmpresa <> ?")
                    .setParameter(1, mlUser).setParameter(2, idEmpresa).getResultList();
            if (!otra.isEmpty()) {
                throw new IllegalArgumentException("Esa cuenta de Mercado Libre ya está conectada a otra empresa");
            }
            em.createNativeQuery("INSERT INTO MercadoLibreCuenta (idEmpresa, mlUserId, accessToken, refreshToken, accessExpira, conectadoPor, creado, actualizado) "
                    + "VALUES (?, ?, ?, ?, DATE_ADD(NOW(), INTERVAL ? SECOND), ?, NOW(), NOW()) ON DUPLICATE KEY UPDATE "
                    + "mlUserId = VALUES(mlUserId), accessToken = VALUES(accessToken), refreshToken = VALUES(refreshToken), "
                    + "accessExpira = VALUES(accessExpira), conectadoPor = VALUES(conectadoPor), actualizado = NOW()")
                    .setParameter(1, idEmpresa).setParameter(2, mlUser)
                    .setParameter(3, EncryptDecryptUtil.encriptar(t.get("access_token").getAsString()))
                    .setParameter(4, EncryptDecryptUtil.encriptar(t.get("refresh_token").getAsString()))
                    .setParameter(5, Math.max(60, t.get("expires_in").getAsLong()))
                    .setParameter(6, idUsuario).executeUpdate();
            return idEmpresa;
        } catch (MlCliente.MlException e) {
            LOG.log(Level.WARNING, "Mercado Libre rechazó la autorización: {0}", e.getMessage());
            throw new IllegalArgumentException("Mercado Libre no aceptó la autorización");
        }
    }

    // ------------------------------------------------------------------ credenciales de la aplicación (por empresa, en la base)

    /** App ID de la empresa o null si no ha capturado credenciales (el App ID no es secreto). */
    public String appId(int idEmpresa) {
        List<?> l = em.createNativeQuery("SELECT appId FROM MercadoLibreConfig WHERE idEmpresa = ?")
                .setParameter(1, idEmpresa).getResultList();
        return l.isEmpty() ? null : (String) l.get(0);
    }

    /** {appId, secret descifrado} o null. Nunca se devuelve a la pantalla. */
    private String[] credenciales(int idEmpresa) {
        List<?> l = em.createNativeQuery("SELECT appId, secretKey FROM MercadoLibreConfig WHERE idEmpresa = ?")
                .setParameter(1, idEmpresa).getResultList();
        if (l.isEmpty()) {
            return null;
        }
        Object[] f = (Object[]) l.get(0);
        String secret = EncryptDecryptUtil.desencriptar((String) f[1]);
        return secret == null ? null : new String[]{(String) f[0], secret};
    }

    /**
     * Guarda App ID y Secret de la empresa. Si el secret viene vacío y ya había credenciales, se conserva el anterior.
     * Si cambia el App ID se desconecta la cuenta (los tokens eran de la otra aplicación).
     */
    public void guardarCredenciales(int idEmpresa, String appId, String secret) {
        String app = appId == null ? "" : appId.trim();
        String sec = secret == null ? "" : secret.trim();
        if (!app.matches("^[0-9]{4,20}$")) {
            throw new IllegalArgumentException("El App ID debe ser numérico");
        }
        String anterior = appId(idEmpresa);
        if (sec.isEmpty() && anterior != null && anterior.equals(app)) {
            return;   // sin cambios
        }
        if (!sec.matches("^[A-Za-z0-9]{10,100}$")) {
            throw new IllegalArgumentException("El Secret no tiene un formato válido");
        }
        String cifrado = EncryptDecryptUtil.encriptar(sec);
        if (cifrado == null) {
            throw new IllegalStateException("No se pudo cifrar (revisa AMX_CRYPTO_KEY)");
        }
        List<?> otra = em.createNativeQuery("SELECT idEmpresa FROM MercadoLibreConfig WHERE appId = ? AND idEmpresa <> ?")
                .setParameter(1, app).setParameter(2, idEmpresa).getResultList();
        if (!otra.isEmpty()) {
            throw new IllegalArgumentException("Ese App ID ya está en uso por otra empresa");
        }
        em.createNativeQuery("INSERT INTO MercadoLibreConfig (idEmpresa, appId, secretKey, creado, actualizado) VALUES (?, ?, ?, NOW(), NOW()) "
                + "ON DUPLICATE KEY UPDATE appId = VALUES(appId), secretKey = VALUES(secretKey), actualizado = NOW()")
                .setParameter(1, idEmpresa).setParameter(2, app).setParameter(3, cifrado).executeUpdate();
        if (anterior != null && !anterior.equals(app)) {
            desconectar(idEmpresa);
        }
    }

    public String urlRetorno() {
        return MlConfig.redirectUri();
    }

    public String urlNotificaciones() {
        return MlConfig.urlNotificaciones();
    }

    public boolean disponible() {
        return MlConfig.disponible();
    }

    public boolean conectada(int idEmpresa) {
        return !em.createNativeQuery("SELECT 1 FROM MercadoLibreCuenta WHERE idEmpresa = ?")
                .setParameter(1, idEmpresa).getResultList().isEmpty();
    }

    public void desconectar(int idEmpresa) {
        em.createNativeQuery("DELETE FROM MercadoLibreCuenta WHERE idEmpresa = ?").setParameter(1, idEmpresa).executeUpdate();
    }

    /** Valida firma, vigencia y nonce de sesión del state; devuelve la empresa a la que se pidió conectar. */
    public int empresaDelState(String state, String nonceSesion) {
        try {
            String[] p = state.split("\\.");
            if (p.length != 4 || nonceSesion == null) {
                throw new IllegalArgumentException();
            }
            String cuerpo = p[0] + "." + p[1] + "." + p[2];
            if (!MessageDigest.isEqual(firmar(cuerpo).getBytes(StandardCharsets.UTF_8), p[3].getBytes(StandardCharsets.UTF_8))
                    || !MessageDigest.isEqual(nonceSesion.getBytes(StandardCharsets.UTF_8), p[2].getBytes(StandardCharsets.UTF_8))
                    || Long.parseLong(p[1]) < System.currentTimeMillis() / 1000) {
                throw new IllegalArgumentException();
            }
            return Integer.parseInt(p[0]);
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("La solicitud de conexión no es válida o caducó. Inténtalo de nuevo.");
        }
    }

    private static String firmar(String texto) {
        try {
            byte[] llave = MessageDigest.getInstance("SHA-256")
                    .digest(("ml-state|" + MyUtil.secreto("AMX_CRYPTO_KEY", true)).getBytes(StandardCharsets.UTF_8));
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(llave, "HmacSHA256"));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(mac.doFinal(texto.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException("No se pudo firmar", e);
        }
    }

    // ------------------------------------------------------------------ tokens

    /** Access token vigente de la empresa; lo renueva (con la fila bloqueada) si está por vencer. */
    public String accessToken(int idEmpresa) throws MlCliente.MlException {
        List<?> l = em.createNativeQuery("SELECT accessToken, refreshToken, accessExpira > DATE_ADD(NOW(), INTERVAL 60 SECOND) "
                + "FROM MercadoLibreCuenta WHERE idEmpresa = ? FOR UPDATE").setParameter(1, idEmpresa).getResultList();
        if (l.isEmpty()) {
            throw new MlCliente.MlException(0, "La empresa no tiene cuenta de Mercado Libre conectada");
        }
        Object[] f = (Object[]) l.get(0);
        boolean vigente = f[2] instanceof Number ? ((Number) f[2]).intValue() != 0 : Boolean.TRUE.equals(f[2]);
        String acceso = EncryptDecryptUtil.desencriptar((String) f[0]);
        if (vigente && acceso != null) {
            return acceso;
        }
        String refresh = EncryptDecryptUtil.desencriptar((String) f[1]);
        if (refresh == null) {
            throw new MlCliente.MlException(0, "No se pudo leer el token guardado (¿cambió AMX_CRYPTO_KEY?). Reconecta la cuenta.");
        }
        String[] cred = credenciales(idEmpresa);
        if (cred == null) {
            throw new MlCliente.MlException(0, "La empresa no tiene credenciales de Mercado Libre");
        }
        JsonObject t = MlCliente.renovar(cred[0], cred[1], refresh);
        em.createNativeQuery("UPDATE MercadoLibreCuenta SET accessToken = ?, refreshToken = ?, "
                + "accessExpira = DATE_ADD(NOW(), INTERVAL ? SECOND), actualizado = NOW() WHERE idEmpresa = ?")
                .setParameter(1, EncryptDecryptUtil.encriptar(t.get("access_token").getAsString()))
                .setParameter(2, EncryptDecryptUtil.encriptar(t.get("refresh_token").getAsString()))
                .setParameter(3, Math.max(60, t.get("expires_in").getAsLong()))
                .setParameter(4, idEmpresa).executeUpdate();
        return t.get("access_token").getAsString();
    }

    // ------------------------------------------------------------------ notificaciones

    /**
     * Procesa una notificación ya recibida (el webhook respondió 200 antes). La notificación solo es un aviso:
     * el pedido se consulta a Mercado Libre con el token de la empresa, nunca se confía en lo que trae el POST.
     */
    @Asynchronous
    public void procesarNotificacion(String topic, String resource, long mlUserId, String applicationId) {
        try {
            if (!"orders_v2".equals(topic) || resource == null) {
                return;
            }
            Matcher m = RECURSO.matcher(resource);
            if (!m.matches()) {
                return;
            }
            List<?> c = em.createNativeQuery("SELECT idEmpresa FROM MercadoLibreCuenta WHERE mlUserId = ?")
                    .setParameter(1, mlUserId).getResultList();
            if (c.isEmpty()) {
                return;   // cuenta desconocida
            }
            int idEmpresa = ((Number) c.get(0)).intValue();
            String appEmpresa = appId(idEmpresa);
            if (applicationId != null && appEmpresa != null && !appEmpresa.equals(applicationId)) {
                LOG.log(Level.WARNING, "Notificación de Mercado Libre con application_id distinto al de la empresa; se ignora");
                return;
            }
            long idPedido = Long.parseLong(m.group(1));

            JsonObject o = MlCliente.pedido(idPedido, accessToken(idEmpresa));
            // El pedido debe ser de la cuenta conectada
            if (!o.has("seller") || o.getAsJsonObject("seller").get("id").getAsLong() != mlUserId) {
                LOG.log(Level.WARNING, "El pedido {0} no pertenece a la cuenta conectada; se ignora", idPedido);
                return;
            }
            String estado = texto(o, "status", 40);
            BigDecimal total = o.has("total_amount") && !o.get("total_amount").isJsonNull() ? o.get("total_amount").getAsBigDecimal() : null;
            String moneda = texto(o, "currency_id", 8);
            String datos = new Gson().toJson(o);
            if (datos.length() > MAX_DATOS) {
                datos = datos.substring(0, MAX_DATOS);
            }
            em.createNativeQuery("INSERT INTO MercadoLibrePedido (idEmpresa, idPedidoMl, estado, total, moneda, avisado, datos, creado, actualizado) "
                    + "VALUES (?, ?, ?, ?, ?, 0, ?, NOW(), NOW()) ON DUPLICATE KEY UPDATE "
                    + "estado = VALUES(estado), total = VALUES(total), moneda = VALUES(moneda), datos = VALUES(datos), actualizado = NOW()")
                    .setParameter(1, idEmpresa).setParameter(2, idPedido).setParameter(3, estado).setParameter(4, total)
                    .setParameter(5, moneda).setParameter(6, datos).executeUpdate();

            // Aviso una sola vez por pedido, y solo cuando ya está pagado (el UPDATE condicional evita duplicados concurrentes)
            if ("paid".equals(estado)) {
                int n = em.createNativeQuery("UPDATE MercadoLibrePedido SET avisado = 1 WHERE idPedidoMl = ? AND avisado = 0")
                        .setParameter(1, idPedido).executeUpdate();
                if (n == 1) {
                    push.avisarPedidoMercadoLibre(idEmpresa, "Pedido en Mercado Libre", resumen(o, total));
                }
            }
        } catch (Exception e) {
            LOG.log(Level.WARNING, "No se pudo procesar la notificación de Mercado Libre: {0}", e.toString());
        }
    }

    private static String resumen(JsonObject o, BigDecimal total) {
        int piezas = 0;
        String primero = null;
        JsonArray items = o.has("order_items") && o.get("order_items").isJsonArray() ? o.getAsJsonArray("order_items") : new JsonArray();
        for (JsonElement e : items) {
            JsonObject it = e.getAsJsonObject();
            piezas += it.has("quantity") ? it.get("quantity").getAsInt() : 0;
            if (primero == null && it.has("item") && it.getAsJsonObject("item").has("title")) {
                primero = it.getAsJsonObject("item").get("title").getAsString();
            }
        }
        String monto = total == null ? "" : String.format(new Locale("es", "MX"), " por $%,.2f", total);
        String art = piezas == 1 ? "1 artículo" : piezas + " artículos";
        String cuerpo = "Pedido pagado" + monto + " · " + art;
        if (primero != null) {
            cuerpo += " · " + primero.replaceAll("[\\p{Cntrl}]", " ").trim();
        }
        return cuerpo.length() > 180 ? cuerpo.substring(0, 180) : cuerpo;
    }

    private static String texto(JsonObject o, String campo, int max) {
        if (!o.has(campo) || o.get(campo).isJsonNull()) {
            return null;
        }
        String s = o.get(campo).getAsString();
        return s.length() > max ? s.substring(0, max) : s;
    }
}
