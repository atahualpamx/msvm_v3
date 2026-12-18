package com.misistemavendemas.util;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonDeserializer;
import com.google.gson.reflect.TypeToken;
import com.misistemavendemas.clases.skydropx.quota.ErrorMessage;
import java.util.Collections;
import java.util.List;

public class MyGsonBuilder {

    public static Gson create() {
        return new GsonBuilder()
            .registerTypeAdapter(
                new TypeToken<List<ErrorMessage>>() {}.getType(),
                (JsonDeserializer<List<ErrorMessage>>) (json, typeOfT, context) -> {
                    if (json.isJsonObject()) {
                        // Si es un objeto, devolvemos una lista vacía
                        return Collections.emptyList();
                    } else if (json.isJsonArray()) {
                        // Si es un arreglo, lo deserializamos normalmente
                        return new Gson().fromJson(json, typeOfT);
                    }
                    return null;
                }
            )
            .create();
    }
}