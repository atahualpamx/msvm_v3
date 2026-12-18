package com.misistemavendemas.mercadolibre;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

/** Llamadas HTTPS a la API de Mercado Libre (OAuth y pedidos). */
final class MlCliente {

    static final class MlException extends Exception {
        final int codigo;

        MlException(int codigo, String mensaje) {
            super(mensaje);
            this.codigo = codigo;
        }
    }

    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    private MlCliente() {
    }

    /** Cambia el code de autorización por tokens. */
    static JsonObject intercambiarCodigo(String appId, String secret, String code) throws MlException {
        Map<String, String> f = new LinkedHashMap<>();
        f.put("grant_type", "authorization_code");
        f.put("client_id", appId);
        f.put("client_secret", secret);
        f.put("code", code);
        f.put("redirect_uri", MlConfig.redirectUri());
        return token(f);
    }

    /** Renueva el access token. El refresh token es de un solo uso: la respuesta trae uno nuevo que hay que guardar. */
    static JsonObject renovar(String appId, String secret, String refreshToken) throws MlException {
        Map<String, String> f = new LinkedHashMap<>();
        f.put("grant_type", "refresh_token");
        f.put("client_id", appId);
        f.put("client_secret", secret);
        f.put("refresh_token", refreshToken);
        return token(f);
    }

    static JsonObject pedido(long idPedido, String accessToken) throws MlException {
        try {
            HttpRequest rq = HttpRequest.newBuilder(URI.create(MlConfig.API_URL + "/orders/" + idPedido))
                    .timeout(Duration.ofSeconds(15)).header("Authorization", "Bearer " + accessToken)
                    .header("Accept", "application/json").GET().build();
            return enviar(rq);
        } catch (MlException e) {
            throw e;
        } catch (Exception e) {
            throw new MlException(0, "No se pudo consultar el pedido: " + e.getClass().getSimpleName());
        }
    }

    private static JsonObject token(Map<String, String> campos) throws MlException {
        try {
            StringBuilder b = new StringBuilder();
            for (Map.Entry<String, String> e : campos.entrySet()) {
                b.append(b.length() == 0 ? "" : "&").append(e.getKey()).append('=')
                        .append(URLEncoder.encode(e.getValue(), StandardCharsets.UTF_8));
            }
            HttpRequest rq = HttpRequest.newBuilder(URI.create(MlConfig.API_URL + "/oauth/token"))
                    .timeout(Duration.ofSeconds(15)).header("Accept", "application/json")
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString(b.toString())).build();
            return enviar(rq);
        } catch (MlException e) {
            throw e;
        } catch (Exception e) {
            throw new MlException(0, "No se pudo contactar a Mercado Libre: " + e.getClass().getSimpleName());
        }
    }

    private static JsonObject enviar(HttpRequest rq) throws Exception {
        HttpResponse<String> r = HTTP.send(rq, HttpResponse.BodyHandlers.ofString());
        // El cuerpo de error no se registra completo: podría incluir datos del token
        if (r.statusCode() / 100 != 2) {
            throw new MlException(r.statusCode(), "Mercado Libre respondió HTTP " + r.statusCode());
        }
        return new JsonParser().parse(r.body()).getAsJsonObject();
    }
}
