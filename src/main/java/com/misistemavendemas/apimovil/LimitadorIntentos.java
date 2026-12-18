package com.misistemavendemas.apimovil;

import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Límite de intentos fallidos de login en memoria: por cuenta (empresa:usuario) y por IP.
 * Tras MAX_FALLOS fallos la clave queda bloqueada BLOQUEO_MS desde el último fallo.
 * (En un clúster de varios nodos cada nodo cuenta por separado; complementar con limit_req de Nginx.)
 */
public final class LimitadorIntentos {

    private static final class Registro {
        int fallos;
        long ultimo;
    }

    private static final Map<String, Registro> REGISTROS = new ConcurrentHashMap<>();
    private static final int MAX_CLAVES = 50_000;

    private LimitadorIntentos() {
    }

    /** Milisegundos que faltan para poder reintentar; 0 si no está bloqueada. */
    public static long bloqueadoMs(String clave, int maxFallos) {
        Registro r = REGISTROS.get(clave);
        if (r == null) {
            return 0;
        }
        long transcurrido = System.currentTimeMillis() - r.ultimo;
        if (transcurrido >= ApiConfig.BLOQUEO_MS) {
            REGISTROS.remove(clave);
            return 0;
        }
        return r.fallos >= maxFallos ? ApiConfig.BLOQUEO_MS - transcurrido : 0;
    }

    public static void fallo(String clave) {
        if (REGISTROS.size() > MAX_CLAVES) {
            limpiar();
        }
        REGISTROS.compute(clave, (k, r) -> {
            long ahora = System.currentTimeMillis();
            if (r == null || ahora - r.ultimo >= ApiConfig.BLOQUEO_MS) {
                r = new Registro();
            }
            r.fallos++;
            r.ultimo = ahora;
            return r;
        });
    }

    public static void exito(String clave) {
        REGISTROS.remove(clave);
    }

    private static void limpiar() {
        long ahora = System.currentTimeMillis();
        for (Iterator<Map.Entry<String, Registro>> it = REGISTROS.entrySet().iterator(); it.hasNext();) {
            if (ahora - it.next().getValue().ultimo >= ApiConfig.BLOQUEO_MS) {
                it.remove();
            }
        }
    }
}
