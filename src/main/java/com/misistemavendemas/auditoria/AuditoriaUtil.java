package com.misistemavendemas.auditoria;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Utilidades para describir entidades en la bitácora sin depender de JPA:
 * toma una "foto" de los campos simples (y el id de las relaciones) y calcula qué cambió.
 * Los campos sensibles (contraseñas, llaves, tokens) y los binarios nunca se registran.
 */
public final class AuditoriaUtil {

    /** Campos que jamás se guardan en la bitácora. */
    private static final Pattern SENSIBLE = Pattern.compile(
            "(?i).*(pass|contrasen|token|secret|apikey|api_key|llave|key|cvv|tarjeta|imagen|img|foto|logo|firma|clavepriv).*");

    private AuditoriaUtil() {
    }

    /** Foto de los campos simples de una entidad: nombre -> valor como texto. */
    public static Map<String, String> foto(Object entidad) {
        Map<String, String> m = new LinkedHashMap<>();
        if (entidad == null) {
            return m;
        }
        for (Class<?> c = entidad.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            for (Field f : c.getDeclaredFields()) {
                int mod = f.getModifiers();
                if (Modifier.isStatic(mod) || Modifier.isTransient(mod) || f.getName().startsWith("_persistence")
                        || SENSIBLE.matcher(f.getName()).matches() || f.getType() == byte[].class
                        || !simple(f.getType()) || f.isSynthetic()) {
                    continue;
                }
                try {
                    f.setAccessible(true);
                    m.put(f.getName(), texto(f.get(entidad)));
                } catch (Exception ex) {
                    // un campo ilegible no debe impedir registrar el resto
                }
            }
        }
        return m;
    }

    /**
     * Solo campos simples. Las relaciones (otras entidades) se omiten a propósito: con carga diferida
     * (lazy) el campo puede estar vacío en una copia y lleno en otra, y la comparación mostraría
     * "cambios" que no existen.
     */
    private static boolean simple(Class<?> t) {
        return t.isPrimitive() || t == String.class || t == Boolean.class || Number.class.isAssignableFrom(t)
                || t == Date.class || t.isEnum() || java.util.Date.class.isAssignableFrom(t) || t == Character.class;
    }

    /** Valor del campo @Id (Integer) de una entidad, o null. */
    public static Integer id(Object entidad) {
        if (entidad == null) {
            return null;
        }
        for (Class<?> k = entidad.getClass(); k != null && k != Object.class; k = k.getSuperclass()) {
            for (Field f : k.getDeclaredFields()) {
                for (java.lang.annotation.Annotation a : f.getAnnotations()) {
                    if (a.annotationType().getSimpleName().equals("Id")) {
                        try {
                            f.setAccessible(true);
                            Object v = f.get(entidad);
                            return v instanceof Number ? ((Number) v).intValue() : null;
                        } catch (Exception ex) {
                            return null;
                        }
                    }
                }
            }
        }
        return null;
    }

    /** Valor como texto; para relaciones devuelve "Clase#id" sin cargar colecciones. */
    static String texto(Object v) {
        if (v == null) {
            return null;
        }
        if (v instanceof BigDecimal) {
            return ((BigDecimal) v).stripTrailingZeros().toPlainString();
        }
        if (v instanceof Date) {
            return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format((Date) v);
        }
        if (v instanceof Number || v instanceof Boolean || v instanceof CharSequence || v instanceof Enum) {
            return String.valueOf(v);
        }
        for (Field f : v.getClass().getDeclaredFields()) {
            for (java.lang.annotation.Annotation a : f.getAnnotations()) {
                if (a.annotationType().getSimpleName().equals("Id")) {
                    try {
                        f.setAccessible(true);
                        return v.getClass().getSimpleName() + "#" + f.get(v);
                    } catch (Exception ex) {
                        return v.getClass().getSimpleName();
                    }
                }
            }
        }
        return v.getClass().getSimpleName();
    }

    /**
     * Compara dos fotos y devuelve {anterior, nuevo} solo con lo que cambió, p. ej.
     * "precio=100; nombre=A" y "precio=120; nombre=B". Devuelve null si no hubo cambios.
     */
    public static String[] diferencias(Map<String, String> antes, Map<String, String> despues) {
        StringBuilder a = new StringBuilder();
        StringBuilder n = new StringBuilder();
        for (Map.Entry<String, String> e : despues.entrySet()) {
            String viejo = antes.get(e.getKey());
            String nuevo = e.getValue();
            if (viejo == null ? nuevo != null : !viejo.equals(nuevo)) {
                if (a.length() > 0) {
                    a.append("; ");
                    n.append("; ");
                }
                a.append(e.getKey()).append('=').append(viejo);
                n.append(e.getKey()).append('=').append(nuevo);
            }
        }
        return a.length() == 0 ? null : new String[]{a.toString(), n.toString()};
    }

    /** Todos los campos como "campo=valor; ..." (altas y bajas). */
    public static String resumen(Map<String, String> foto) {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> e : foto.entrySet()) {
            if (e.getValue() != null) {
                if (sb.length() > 0) {
                    sb.append("; ");
                }
                sb.append(e.getKey()).append('=').append(e.getValue());
            }
        }
        return sb.toString();
    }

    public static String recortar(String s, int max) {
        if (s == null || s.length() <= max) {
            return s;
        }
        return s.substring(0, Math.max(0, max - 1)) + "…";
    }
}
