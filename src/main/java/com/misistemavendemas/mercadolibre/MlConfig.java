package com.misistemavendemas.mercadolibre;

import com.misistemavendemas.util.MyUtil;

/**
 * Parámetros de Mercado Libre que son de la instalación (no de cada empresa).
 * App ID y Secret NO van aquí: cada empresa los captura en la pantalla Empresa y se guardan cifrados en la base.
 *
 *  AMX_ML_REDIRECT_URI  URL pública HTTPS del sistema para el retorno del OAuth: https://TU-DOMINIO/resources/ml/callback
 *                       (es la misma para todas las empresas; cada cliente la registra en su aplicación de Mercado Libre)
 *  AMX_CRYPTO_KEY       (ya existente) cifra los secretos y tokens guardados en la base
 */
final class MlConfig {

    static final String AUTH_URL = "https://auth.mercadolibre.com.mx/authorization";
    static final String API_URL = "https://api.mercadolibre.com";
    private static final String SUFIJO = "/callback";

    private MlConfig() {
    }

    static String redirectUri() {
        return MyUtil.secreto("AMX_ML_REDIRECT_URI", false);
    }

    /** URL a la que Mercado Libre manda los avisos de pedidos (se deriva de la de retorno). */
    static String urlNotificaciones() {
        String r = redirectUri();
        return r != null && r.endsWith(SUFIJO) ? r.substring(0, r.length() - SUFIJO.length()) + "/notificaciones" : null;
    }

    static boolean disponible() {
        String r = redirectUri();
        return r != null && r.startsWith("https://") && MyUtil.secreto("AMX_CRYPTO_KEY", false) != null;
    }
}
