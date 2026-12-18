package com.misistemavendemas.apimovil;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.util.LinkedHashMap;
import java.util.Map;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

/** Utilidades de respuesta JSON (Gson, mismo criterio que el resto de los recursos del proyecto). */
public final class Respuestas {

    public static final Gson GSON = new GsonBuilder().serializeNulls().disableHtmlEscaping().create();

    private Respuestas() {
    }

    public static Response ok(Object cuerpo) {
        return Response.ok(GSON.toJson(cuerpo), MediaType.APPLICATION_JSON_TYPE).build();
    }

    public static Response error(int estado, String codigo, String mensaje) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("error", codigo);
        m.put("mensaje", mensaje);
        return Response.status(estado).entity(GSON.toJson(m)).type(MediaType.APPLICATION_JSON_TYPE).build();
    }

    /** Lee el cuerpo JSON a un tipo; cuerpo vacío/inválido o demasiado grande → 400. */
    public static <T> T leer(String cuerpo, Class<T> tipo) {
        if (cuerpo == null || cuerpo.trim().isEmpty() || cuerpo.length() > 200_000) {
            throw new ApiException(400, "cuerpo_invalido", "Cuerpo de la petición inválido");
        }
        try {
            T t = GSON.fromJson(cuerpo, tipo);
            if (t == null) {
                throw new ApiException(400, "cuerpo_invalido", "Cuerpo de la petición inválido");
            }
            return t;
        } catch (com.google.gson.JsonParseException e) {
            throw new ApiException(400, "cuerpo_invalido", "Cuerpo de la petición inválido");
        }
    }
}
