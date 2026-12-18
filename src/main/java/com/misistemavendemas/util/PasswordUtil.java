package com.misistemavendemas.util;


import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.mindrot.jbcrypt.BCrypt;

/**
 *
 * @author AtahualpaMx
 */

/**
 * Manejo de contraseñas con BCrypt.
 *
 * Las contraseñas antiguas se guardaron como MD5 (32 caracteres hexadecimales).
 * {@link #verificar(String, String)} acepta ambos formatos para que los usuarios
 * existentes puedan entrar; después de un login correcto con hash MD5 se debe
 * guardar {@link #hash(String)} para migrar al nuevo formato.
 */
public final class PasswordUtil {

    private static final Logger LOG = Logger.getLogger(PasswordUtil.class.getName());
    private static final int COSTO_BCRYPT = 12;
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final String CARACTERES_TEMPORAL = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789";

    private PasswordUtil() {
    }

    public static String hash(String textoPlano) {
        return BCrypt.hashpw(textoPlano, BCrypt.gensalt(COSTO_BCRYPT));
    }

    public static boolean esHashBCrypt(String guardado) {
        return guardado != null && (guardado.startsWith("$2a$") || guardado.startsWith("$2b$") || guardado.startsWith("$2y$"));
    }

    public static boolean esHashLegado(String guardado) {
        return guardado != null && guardado.matches("[0-9a-fA-F]{32}");
    }

    public static boolean verificar(String textoPlano, String guardado) {
        if (textoPlano == null || guardado == null) {
            return false;
        }
        try {
            if (esHashBCrypt(guardado)) {
                return BCrypt.checkpw(textoPlano, guardado);
            }
            if (esHashLegado(guardado)) {
                byte[] calculado = MD5.MD5(textoPlano).getBytes(StandardCharsets.US_ASCII);
                byte[] esperado = guardado.toLowerCase().getBytes(StandardCharsets.US_ASCII);
                return MessageDigest.isEqual(calculado, esperado);
            }
        } catch (Exception ex) {
            LOG.log(Level.SEVERE, "No se pudo verificar la contraseña", ex);
        }
        return false;
    }

    /** Contraseña temporal aleatoria para altas y reseteos de usuario. */
    public static String generarTemporal() {
        StringBuilder sb = new StringBuilder(10);
        for (int i = 0; i < 10; i++) {
            sb.append(CARACTERES_TEMPORAL.charAt(RANDOM.nextInt(CARACTERES_TEMPORAL.length())));
        }
        return sb.toString();
    }
}
