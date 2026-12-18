package com.misistemavendemas.apimovil;

import com.misistemavendemas.util.MyUtil;

/**
 * Configuración del API móvil (todo por variables de entorno / propiedades del sistema).
 *
 *  AMX_API_JWT_SECRET      obligatoria, mínimo 32 caracteres (distinta de AMX_JWT_SECRET). Sin ella el API responde 503.
 *  AMX_API_MOVIL=false     apaga el API.
 *  AMX_API_PERMITIR_HTTP   true solo en desarrollo; en producción el API exige HTTPS (o X-Forwarded-Proto desde Nginx local).
 *  AMX_API_ACCESO_MIN      vigencia del token de acceso en minutos (15 por omisión, máx. 60).
 *  AMX_API_REFRESH_DIAS    vigencia del token de renovación en días (14 por omisión, máx. 60).
 */
public final class ApiConfig {

    public static final String ISSUER = "amx-api";
    public static final String AUDIENCE = "amx-movil";
    public static final int MAX_FALLOS = 5;
    public static final long BLOQUEO_MS = 15 * 60 * 1000L;

    private ApiConfig() {
    }

    public static boolean habilitada() {
        return !"false".equalsIgnoreCase(leer("AMX_API_MOVIL"));
    }

    /** Secreto de firma; lanza IllegalStateException si falta o es corto. */
    public static byte[] secreto() {
        String s = leer("AMX_API_JWT_SECRET");
        if (s == null || s.length() < 32) {
            throw new IllegalStateException("AMX_API_JWT_SECRET no configurada (mínimo 32 caracteres)");
        }
        return s.getBytes(java.nio.charset.StandardCharsets.UTF_8);
    }

    public static boolean secretoConfigurado() {
        String s = leer("AMX_API_JWT_SECRET");
        return s != null && s.length() >= 32;
    }

    public static boolean permitirHttp() {
        return "true".equalsIgnoreCase(leer("AMX_API_PERMITIR_HTTP"));
    }

    public static int accesoMinutos() {
        return entero("AMX_API_ACCESO_MIN", 15, 1, 60);
    }

    public static int refreshDias() {
        return entero("AMX_API_REFRESH_DIAS", 14, 1, 60);
    }

    private static int entero(String nombre, int porOmision, int min, int max) {
        try {
            int v = Integer.parseInt(leer(nombre).trim());
            return Math.max(min, Math.min(max, v));
        } catch (Exception e) {
            return porOmision;
        }
    }

    private static String leer(String nombre) {
        try {
            return MyUtil.secreto(nombre, false);
        } catch (Exception e) {
            return null;
        }
    }
}
