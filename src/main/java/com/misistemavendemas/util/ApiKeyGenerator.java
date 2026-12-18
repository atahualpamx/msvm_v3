package com.misistemavendemas.util;

import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * Genera la API Key de un dispositivo como HMAC-SHA256(secreto del servidor, MAC + tienda).
 * Sin el secreto (variable AMX_APIKEY_SECRET) la llave no se puede calcular a partir de datos públicos.
 */
public class ApiKeyGenerator {

    public static String generateApiKey(String macAddress) throws NoSuchAlgorithmException {
        String secreto = MyUtil.secreto("AMX_APIKEY_SECRET", true);
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secreto.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] hash = mac.doFinal(macAddress.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(hash);
        } catch (InvalidKeyException e) {
            throw new IllegalStateException("Secreto AMX_APIKEY_SECRET inválido", e);
        }
    }
}
