package com.misistemavendemas.services;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.misistemavendemas.clases.mercadopago.*;
import com.misistemavendemas.entities.ConfiguracionTerminalPago;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.primefaces.shaded.json.JSONArray;
import org.primefaces.shaded.json.JSONObject;

public class MercadoPagoPointService {

    private static final Logger LOG = Logger.getLogger(MercadoPagoPointService.class.getName());
    private static final String MP_ORDERS_URL = "https://api.mercadopago.com/v1/orders";
    private static final String MP_TERMINALS_LIST_URL = "https://api.mercadopago.com/terminals/v1/list";
    private static final String MP_TERMINALS_SETUP_URL = "https://api.mercadopago.com/terminals/v1/setup";

    /**
     * Envía una orden de cobro a la terminal Point Smart
     * @param accessToken Token de la terminal (Test o Prod)
     * @param terminalId Serial/ID de la terminal (ej: NEWLAND_N950__N950NCB801293324)
     * @param monto Monto a cobrar en String (ej: "24.00")
     * @param referenciaExterna Referencia interna de la venta o folio
     * @param descripcion Descripción en pantalla
     * @return Respuesta JSON de Mercado Pago
     */
    public PointOrderResponse crearOrdenCobroPoint(String accessToken, String terminalId, String monto, String referenciaExterna, String descripcion, boolean imprimeVoucher) {
        try {
            // Generar clave de idempotencia única para evitar cobros duplicados
            String idempotencyKey = UUID.randomUUID().toString();

            // Convertir el monto recibido a BigDecimal para mayor precisión numérica
            BigDecimal amount = new BigDecimal(monto).setScale(2, java.math.RoundingMode.HALF_UP);

            // Instanciar el DTO y serializarlo a JSON usando Gson
            PointPaymentRequest paymentRequest = new PointPaymentRequest(referenciaExterna, amount.toPlainString(), terminalId, descripcion, imprimeVoucher);
            Gson gson = new Gson();
            String jsonPayload = gson.toJson(paymentRequest);

            HttpClient client = HttpClient.newBuilder().connectTimeout(java.time.Duration.ofSeconds(5)).build();
            HttpRequest request = HttpRequest.newBuilder().timeout(java.time.Duration.ofSeconds(15))
                    .uri(URI.create(MP_ORDERS_URL))
                    .header("Content-Type", "application/json")
                    .header("X-Idempotency-Key", idempotencyKey)
                    .header("Authorization", "Bearer " + accessToken)
                    .POST(HttpRequest.BodyPublishers.ofString(jsonPayload))
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() == 200 || response.statusCode() == 201) {
                PointOrderResponse orderResponse = gson.fromJson(response.body(), PointOrderResponse.class);
                LOG.info("Orden enviada exitosamente a la terminal: " + response.body());
                return orderResponse;
            } else {
                LOG.log(Level.SEVERE, "Error al enviar la orden. Status: {0}, Response: {1}", 
                        new Object[]{response.statusCode(), response.body()});
                return null;
            }

        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Excepción al conectar con Mercado Pago", e);
            return null;
        }
    }

    public PointOrderResponse consultarEstadoOrden(String paymentIntentId, ConfiguracionTerminalPago ctp) throws Exception {
        HttpClient client = HttpClient.newBuilder().connectTimeout(java.time.Duration.ofSeconds(5)).build();
        HttpRequest request = HttpRequest.newBuilder().timeout(java.time.Duration.ofSeconds(15))
                .uri(URI.create(MP_ORDERS_URL + "/" + paymentIntentId))
                .header("Authorization", "Bearer " + ctp.getAccessToken())
                .GET()
                .build();

        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        Gson gson = new Gson();
        PointOrderResponse orderResponse = gson.fromJson(response.body(), PointOrderResponse.class);
        return orderResponse; // Retorna el JSON para verificar si status es "FINISHED" o "ABANDONED"
    }

    /**
     * Cancela una orden de cobro activa en la terminal Point Smart.
     * 
     * @param accessToken Token de la terminal (Test o Prod)
     * @param orderId ID de la orden generada previamente (ej: ORD0000ABCD222233334444555566)
     * @return PointOrderResponse con el estado "canceled" o null si ocurre un error.
     */
    public PointOrderResponse cancelarCobroPoint(String accessToken, String orderId) {
        try {
            if (orderId == null || orderId.trim().isEmpty()) {
                LOG.warning("No se proporcionó un orderId válido para cancelar.");
                return null;
            }

            String url = String.format("https://api.mercadopago.com/v1/orders/%s/cancel", orderId.trim());
            String idempotencyKey = UUID.randomUUID().toString();

            HttpClient client = HttpClient.newBuilder().connectTimeout(java.time.Duration.ofSeconds(5)).build();
            HttpRequest request = HttpRequest.newBuilder().timeout(java.time.Duration.ofSeconds(15))
                    .uri(URI.create(url))
                    .header("Content-Type", "application/json")
                    .header("X-Idempotency-Key", idempotencyKey)
                    .header("Authorization", "Bearer " + accessToken)
                    .POST(HttpRequest.BodyPublishers.noBody()) // Petición POST sin payload
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() == 200 || response.statusCode() == 201) {
                LOG.info("Orden cancelada exitosamente: " + response.body());
                Gson gson = new Gson();
                return gson.fromJson(response.body(), PointOrderResponse.class);
            } else {
                LOG.log(Level.SEVERE, "Error al cancelar la orden {0}. Status: {1}, Response: {2}", 
                        new Object[]{orderId, response.statusCode(), response.body()});
                return null;
            }

        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Excepción al cancelar la orden en Mercado Pago: " + orderId, e);
            return null;
        }
    }

    /**
     * Consulta el operating_mode actual (PDV o STANDALONE) de una terminal registrada en MP.
     * 
     * @param config Configuración de la terminal
     * @return El modo de operación actual (ej: "STANDALONE" o "PDV") o null en caso de error/no encontrado.
     */
    public String obtenerModoOperacionTerminal(ConfiguracionTerminalPago config) {
        if (config == null || config.getAccessToken() == null || config.getDeviceId() == null) {
            return null;
        }

        try {
            HttpClient client = HttpClient.newBuilder().connectTimeout(java.time.Duration.ofSeconds(5)).build();
            HttpRequest request = HttpRequest.newBuilder().timeout(java.time.Duration.ofSeconds(15))
                    .uri(URI.create(MP_TERMINALS_LIST_URL))
                    .header("Authorization", "Bearer " + config.getAccessToken().trim())
                    .header("Accept", "application/json")
                    .GET()
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() == 200) {
                Gson gson = new Gson();
                JsonObject jsonResponse = gson.fromJson(response.body(), JsonObject.class);

                if (jsonResponse.has("data") && jsonResponse.getAsJsonObject("data").has("terminals")) {
                    JsonArray terminals = jsonResponse.getAsJsonObject("data").getAsJsonArray("terminals");
                    for (JsonElement element : terminals) {
                        JsonObject term = element.getAsJsonObject();
                        if (term.has("id") && config.getDeviceId().trim().equalsIgnoreCase(term.get("id").getAsString().trim())) {
                            return term.has("operating_mode") ? term.get("operating_mode").getAsString() : null;
                        }
                    }
                }
            } else {
                LOG.log(Level.WARNING, "Error al consultar terminales MP. Status: {0}, Response: {1}", 
                        new Object[]{response.statusCode(), response.body()});
            }
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Excepción al consultar modo de operación en Mercado Pago", e);
        }
        return null;
    }

    /**
     * Actualiza el modo de operación (PDV o STANDALONE) de la terminal vía PATCH.
     * 
     * @param config Configuración de la terminal
     * @param nuevoModo Nuevo estado a aplicar ("PDV" o "STANDALONE")
     * @return true si el cambio se aplicó correctamente; false de lo contrario.
     */
    public boolean cambiarModoOperacionTerminal(ConfiguracionTerminalPago config, String nuevoModo) {
        if (config == null || config.getAccessToken() == null || config.getDeviceId() == null || nuevoModo == null) {
            return false;
        }

        try {
            // Construcción del Payload en el formato exacto de Mercado Pago
            JsonObject root = new JsonObject();
            JsonArray terminalsArr = new JsonArray();
            JsonObject termObj = new JsonObject();
            termObj.addProperty("id", config.getDeviceId().trim());
            termObj.addProperty("operating_mode", nuevoModo.trim().toUpperCase());
            terminalsArr.add(termObj);
            root.add("terminals", terminalsArr);

            Gson gson = new Gson();
            String jsonPayload = gson.toJson(root);

            HttpClient client = HttpClient.newBuilder().connectTimeout(java.time.Duration.ofSeconds(5)).build();
            HttpRequest request = HttpRequest.newBuilder().timeout(java.time.Duration.ofSeconds(15))
                    .uri(URI.create(MP_TERMINALS_SETUP_URL))
                    .header("Authorization", "Bearer " + config.getAccessToken().trim())
                    .header("Content-Type", "application/json")
                    .header("Accept", "application/json")
                    .method("PATCH", HttpRequest.BodyPublishers.ofString(jsonPayload))
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() == 200 || response.statusCode() == 204) {
                LOG.info("Modo de operación de la terminal actualizado a " + nuevoModo + " exitosamente.");
                return true;
            } else {
                LOG.log(Level.SEVERE, "Error al actualizar el modo de la terminal {0}. Status: {1}, Response: {2}", 
                        new Object[]{config.getDeviceId(), response.statusCode(), response.body()});
                return false;
            }

        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Excepción al actualizar modo de operación en Mercado Pago", e);
            return false;
        }
    }
    
    /**
     * Obtiene el User ID del usuario propietario del Access Token
     */
    public String obtenerUserId(String accessToken) {
        try {
            if (accessToken == null || accessToken.trim().isEmpty()) {
                return null;
            }

            int lastDashIndex = accessToken.lastIndexOf('-');
            if (lastDashIndex != -1 && lastDashIndex < accessToken.length() - 1) {
                return accessToken.substring(lastDashIndex + 1);
            }

            return null;
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error al obtener user_id de Mercado Pago", e);
        }
        return null;
    }

    /**
     * Consulta el store_id de una sucursal buscando por su external_id o lista general
     */
    public String obtenerStoreId(String accessToken, String userId, String externalId) {
        try {
            String endpoint = "https://api.mercadopago.com/users/" + userId + "/stores/search";
            if (externalId != null && !externalId.trim().isEmpty()) {
                endpoint += "?external_id=" + externalId;
            }

            URL url = new URL(endpoint);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setConnectTimeout(5000);
            conn.setReadTimeout(15000);
            conn.setRequestMethod("GET");
            conn.setRequestProperty("Authorization", "Bearer " + accessToken);
            conn.setRequestProperty("Accept", "application/json");

            if (conn.getResponseCode() == 200) {
                BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), "UTF-8"));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null) {
                    sb.append(line);
                }
                
                JSONObject response = new JSONObject(sb.toString());
                JSONArray results = response.getJSONArray("results");
                if (results.length() > 0) {
                    // Retorna el ID de la primera tienda encontrada
                    return String.valueOf(results.getJSONObject(0).get("id"));
                }
            }
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error al obtener Store ID", e);
        }
        return null;
    }

    /**
     * Obtiene la lista de terminales (Point) vinculadas a la cuenta
     */
    public List<JSONObject> obtenerDispositivosPoint(String accessToken, String storeId) {
        List<JSONObject> dispositivos = new ArrayList<>();
        try {
            URL url = new URL("https://api.mercadopago.com/terminals/v1/list?limit=50&store_id=" + storeId);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setConnectTimeout(5000);
            conn.setReadTimeout(15000);
            conn.setRequestMethod("GET");
            conn.setRequestProperty("Authorization", "Bearer " + accessToken);
            conn.setRequestProperty("Accept", "application/json");

            if (conn.getResponseCode() == 200) {
                BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), "UTF-8"));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null) {
                    sb.append(line);
                }

                JSONObject response = new JSONObject(sb.toString());

                // 1. Verificar si existe y no es nulo el objeto "data"
                if (response.has("data") && !response.isNull("data")) {
                    JSONObject data = response.getJSONObject("data");

                    // 2. Usar optJSONArray para evitar que dispare JSONException si no viene "terminals"
                    JSONArray devices = data.optJSONArray("terminals");
                    if (devices != null) {
                        for (int i = 0; i < devices.length(); i++) {
                            dispositivos.add(devices.getJSONObject(i));
                        }
                    }
                }
            } else {
                LOG.log(Level.WARNING, "Error en respuesta MP. HTTP Status: {0}", conn.getResponseCode());
            }
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error al obtener terminales Point", e);
        }
        return dispositivos;
    }
}