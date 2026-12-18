package com.misistemavendemas.apimovil;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.misistemavendemas.util.MyUtil;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.Signature;
import java.security.spec.PKCS8EncodedKeySpec;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Envío de notificaciones con Firebase Cloud Messaging (API HTTP v1), sin librerías externas.
 * Credenciales: archivo JSON de la cuenta de servicio, cuya ruta va en la variable AMX_FCM_CREDENCIALES.
 * Si no está configurada, las notificaciones quedan desactivadas (no es un error).
 */
final class FcmCliente {

    enum Resultado { OK, TOKEN_INVALIDO, ERROR }

    private static final Logger LOG = Logger.getLogger(FcmCliente.class.getName());
    private static final Gson GSON = new Gson();
    private static final String SCOPE = "https://www.googleapis.com/auth/firebase.messaging";

    private static JsonObject cuenta;
    private static PrivateKey clave;
    private static String accessToken;
    private static long accessExpira;

    private FcmCliente() {
    }

    static String rutaCredenciales() {
        try {
            String r = MyUtil.secreto("AMX_FCM_CREDENCIALES", false);
            return r == null || r.trim().isEmpty() ? null : r.trim();
        } catch (Exception e) {
            return null;
        }
    }

    static boolean configurado() {
        return rutaCredenciales() != null;
    }

    static Resultado enviar(String tokenDispositivo, String titulo, String cuerpo, Map<String, String> datos) {
        try {
            cargarCuenta();
            Map<String, Object> notif = new LinkedHashMap<>();
            notif.put("title", titulo);
            notif.put("body", cuerpo);
            Map<String, Object> canal = new LinkedHashMap<>();
            canal.put("channel_id", "movimientos");
            Map<String, Object> android = new LinkedHashMap<>();
            android.put("priority", "HIGH");
            android.put("notification", canal);
            Map<String, Object> msg = new LinkedHashMap<>();
            msg.put("token", tokenDispositivo);
            msg.put("notification", notif);
            msg.put("data", datos);
            msg.put("android", android);
            Map<String, Object> raiz = new LinkedHashMap<>();
            raiz.put("message", msg);
            String json = GSON.toJson(raiz);

            String url = "https://fcm.googleapis.com/v1/projects/" + cuenta.get("project_id").getAsString() + "/messages:send";

            for (int intento = 0; intento < 2; intento++) {
                String[] r = post(url, json, "application/json; charset=UTF-8", "Bearer " + tokenAcceso());
                int codigo = Integer.parseInt(r[0]);
                if (codigo == 200) {
                    return Resultado.OK;
                }
                if (codigo == 401 && intento == 0) {
                    invalidarAcceso();   // el token de acceso caducó antes de lo previsto: se pide otro y se reintenta
                    continue;
                }
                if (codigo == 404 || r[1].contains("UNREGISTERED")) {
                    return Resultado.TOKEN_INVALIDO;
                }
                LOG.log(Level.WARNING, "FCM respondió {0}: {1}", new Object[]{codigo, recortar(r[1])});
                return Resultado.ERROR;
            }
            return Resultado.ERROR;
        } catch (Exception e) {
            LOG.log(Level.WARNING, "No se pudo enviar la notificación: {0}", e.toString());
            return Resultado.ERROR;
        }
    }

    // ------------------------------------------------------------------ autenticación (OAuth2 con cuenta de servicio)

    private static synchronized void cargarCuenta() throws Exception {
        if (cuenta != null) {
            return;
        }
        String ruta = rutaCredenciales();
        if (ruta == null) {
            throw new IllegalStateException("AMX_FCM_CREDENCIALES no configurada");
        }
        JsonObject c = GSON.fromJson(new String(Files.readAllBytes(Paths.get(ruta)), StandardCharsets.UTF_8), JsonObject.class);

        if (c.has("project_info") || c.has("client")) {
            throw new IllegalStateException("AMX_FCM_CREDENCIALES apunta a google-services.json (configuración de la app). "
                    + "Se necesita la clave de la CUENTA DE SERVICIO: Firebase > Configuración del proyecto > Cuentas de servicio > Generar nueva clave privada");
        }
        for (String k : new String[]{"type", "project_id", "private_key", "client_email", "token_uri"}) {
            if (!c.has(k) || c.get(k).isJsonNull()) {
                throw new IllegalStateException("El archivo de credenciales no es una clave de cuenta de servicio: falta el campo " + k);
            }
        }
        if (!"service_account".equals(c.get("type").getAsString())) {
            throw new IllegalStateException("El archivo de credenciales no es de tipo service_account");
        }
        
        String pem = c.get("private_key").getAsString()
                .replace("-----BEGIN PRIVATE KEY-----", "").replace("-----END PRIVATE KEY-----", "").replaceAll("\\s", "");
        clave = KeyFactory.getInstance("RSA").generatePrivate(new PKCS8EncodedKeySpec(Base64.getDecoder().decode(pem)));
        cuenta = c;
    }

    private static synchronized void invalidarAcceso() {
        accessToken = null;
    }

    private static synchronized String tokenAcceso() throws Exception {
        long ahora = System.currentTimeMillis();
        if (accessToken != null && ahora < accessExpira - 60_000L) {
            return accessToken;
        }
        String tokenUri = cuenta.get("token_uri").getAsString();
        long iat = ahora / 1000L;
        JsonObject claims = new JsonObject();
        claims.addProperty("iss", cuenta.get("client_email").getAsString());
        claims.addProperty("scope", SCOPE);
        claims.addProperty("aud", tokenUri);
        claims.addProperty("iat", iat);
        claims.addProperty("exp", iat + 3600L);
        String cabecera = b64("{\"alg\":\"RS256\",\"typ\":\"JWT\"}".getBytes(StandardCharsets.UTF_8));
        String firmar = cabecera + "." + b64(claims.toString().getBytes(StandardCharsets.UTF_8));
        Signature s = Signature.getInstance("SHA256withRSA");
        s.initSign(clave);
        s.update(firmar.getBytes(StandardCharsets.UTF_8));
        String jwt = firmar + "." + b64(s.sign());

        String cuerpo = "grant_type=" + java.net.URLEncoder.encode("urn:ietf:params:oauth:grant-type:jwt-bearer", "UTF-8")
                + "&assertion=" + java.net.URLEncoder.encode(jwt, "UTF-8");
        String[] r = post(tokenUri, cuerpo, "application/x-www-form-urlencoded", null);
        if (!"200".equals(r[0])) {
            throw new IllegalStateException("Google rechazó las credenciales (" + r[0] + ")");
        }
        JsonObject resp = GSON.fromJson(r[1], JsonObject.class);
        accessToken = resp.get("access_token").getAsString();
        accessExpira = ahora + resp.get("expires_in").getAsLong() * 1000L;
        return accessToken;
    }

    // ------------------------------------------------------------------ HTTP

    /** @return {codigoHttp, cuerpo} */
    private static String[] post(String destino, String cuerpo, String tipo, String autorizacion) throws Exception {
        if (!destino.startsWith("https://")) {
            throw new IllegalArgumentException("Solo HTTPS");
        }
        HttpURLConnection c = (HttpURLConnection) new URL(destino).openConnection();
        try {
            c.setConnectTimeout(5000);
            c.setReadTimeout(10000);
            c.setRequestMethod("POST");
            c.setDoOutput(true);
            c.setRequestProperty("Content-Type", tipo);
            if (autorizacion != null) {
                c.setRequestProperty("Authorization", autorizacion);
            }
            try (OutputStream o = c.getOutputStream()) {
                o.write(cuerpo.getBytes(StandardCharsets.UTF_8));
            }
            int codigo = c.getResponseCode();
            InputStream in = codigo >= 400 ? c.getErrorStream() : c.getInputStream();
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            if (in != null) {
                byte[] b = new byte[4096];
                int n;
                while ((n = in.read(b)) > 0 && bos.size() < 65536) {
                    bos.write(b, 0, n);
                }
                in.close();
            }
            return new String[]{String.valueOf(codigo), new String(bos.toByteArray(), StandardCharsets.UTF_8)};
        } finally {
            c.disconnect();
        }
    }

    private static String b64(byte[] d) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(d);
    }

    private static String recortar(String s) {
        return s == null ? "" : (s.length() > 300 ? s.substring(0, 300) : s);
    }
}
