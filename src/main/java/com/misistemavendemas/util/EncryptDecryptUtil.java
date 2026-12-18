package com.misistemavendemas.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * Cifrado autenticado AES-256-GCM con IV aleatorio. La llave sale de la variable de entorno
 * (o propiedad de sistema) AMX_CRYPTO_KEY; no está en el código.
 *
 * Migración: si se define AMX_CRYPTO_LEGACY_KEY (la llave AES/ECB anterior, de 16 caracteres),
 * los enlaces viejos se siguen pudiendo leer. Quita esa variable cuando ya no los necesites.
 */
public class EncryptDecryptUtil {

    private static final Logger LOG = Logger.getLogger(EncryptDecryptUtil.class.getName());
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int IV_LEN = 12;
    private static final int TAG_BITS = 128;

    private static SecretKeySpec claveGcm() throws Exception {
        String secreto = MyUtil.secreto("AMX_CRYPTO_KEY", true);
        byte[] llave = MessageDigest.getInstance("SHA-256").digest(secreto.getBytes(StandardCharsets.UTF_8));
        return new SecretKeySpec(llave, "AES");
    }

    public static String encriptar(String texto) {
        try {
            byte[] iv = new byte[IV_LEN];
            RANDOM.nextBytes(iv);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, claveGcm(), new GCMParameterSpec(TAG_BITS, iv));
            byte[] cifrado = cipher.doFinal(texto.getBytes(StandardCharsets.UTF_8));
            byte[] salida = new byte[IV_LEN + cifrado.length];
            System.arraycopy(iv, 0, salida, 0, IV_LEN);
            System.arraycopy(cifrado, 0, salida, IV_LEN, cifrado.length);
            return Base64.getUrlEncoder().withoutPadding().encodeToString(salida);
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "No se pudo cifrar", e);
            return null;
        }
    }

    /** @return el texto descifrado, o null si el token no es válido. */
    public static String desencriptar(String textoEncriptado) {
        if (textoEncriptado == null || textoEncriptado.isEmpty()) {
            return null;
        }
        try {
            byte[] datos = Base64.getUrlDecoder().decode(textoEncriptado);
            if (datos.length > IV_LEN + 16) {
                try {
                    byte[] iv = Arrays.copyOfRange(datos, 0, IV_LEN);
                    Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
                    cipher.init(Cipher.DECRYPT_MODE, claveGcm(), new GCMParameterSpec(TAG_BITS, iv));
                    return new String(cipher.doFinal(datos, IV_LEN, datos.length - IV_LEN), StandardCharsets.UTF_8);
                } catch (javax.crypto.AEADBadTagException e) {
                    // no es un token GCM; se intenta el formato anterior si hay llave legada
                }
            }
            return descifrarLegado(datos);
        } catch (Exception e) {
            return null;
        }
    }

    private static String descifrarLegado(byte[] datos) {
        String legada = MyUtil.secreto("AMX_CRYPTO_LEGACY_KEY", false);
        if (legada == null || legada.getBytes(StandardCharsets.UTF_8).length != 16) {
            return null;
        }
        try {
            Cipher cipher = Cipher.getInstance("AES");
            cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(legada.getBytes(StandardCharsets.UTF_8), "AES"));
            return new String(cipher.doFinal(datos), StandardCharsets.UTF_8);
        } catch (Exception e) {
            return null;
        }
    }
}
