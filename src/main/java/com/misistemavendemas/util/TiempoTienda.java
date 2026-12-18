package com.misistemavendemas.util;

import java.time.DateTimeException;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;

/**
 * Hora local de una tienda: hora de la zona base + "Diferencia de horas" de la configuración de la empresa.
 * La zona base es America/Mexico_City (cambiable con la variable AMX_ZONA_BASE) y NO depende de la zona del servidor.
 * Ej.: una tienda en Tijuana (2 horas menos que Ciudad de México) usa diferencia = -2; una de Cancún, +1 en horario de invierno de CDMX.
 */
public final class TiempoTienda {

    private static final ZoneId ZONA_BASE = resolverZona();

    private TiempoTienda() {
    }

    private static ZoneId resolverZona() {
        String z = System.getenv("AMX_ZONA_BASE");
        if (z != null && !z.trim().isEmpty()) {
            try {
                return ZoneId.of(z.trim());
            } catch (DateTimeException e) {
                // zona inválida: se usa la predeterminada
            }
        }
        return ZoneId.of("America/Mexico_City");
    }

    public static ZoneId zonaBase() {
        return ZONA_BASE;
    }

    /** Hora actual de la tienda. */
    public static LocalDateTime ahora(int diferenciaHoras) {
        int d = Math.max(-23, Math.min(23, diferenciaHoras));
        return LocalDateTime.now(ZONA_BASE).plusHours(d);
    }

    /** Hora actual de la tienda como Date (hora de pared, igual que el resto de fechas guardadas). */
    public static Date ahoraDate(int diferenciaHoras) {
        return MyUtil.convertirToDate(ahora(diferenciaHoras));
    }
}
