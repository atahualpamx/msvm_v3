/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/JSF/JSFManagedBean.java to edit this template
 */
package com.misistemavendemas.bean;

import com.google.gson.Gson;
import com.misistemavendemas.clases.AmxPrintConf;
import com.misistemavendemas.util.MyUtil;
import jakarta.inject.Named;
import jakarta.faces.view.ViewScoped;
import java.io.Serializable;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 *
 * @author UsuarioSG
 */
@Named(value = "impresionBean")
@ViewScoped
public class ImpresionBean implements Serializable {
    private List<AmxPrintConf> impresion;
    private final Logger LOG = Logger.getLogger(ImpresionBean.class.getCanonicalName());        

    public List<AmxPrintConf> getImpresion() {
        return impresion;
    }

    public void setImpresion(List<AmxPrintConf> impresion) {
        this.impresion = impresion;
    }
    
    public ImpresionBean() {
    }
        
    public void enviar_impresion() {
        try {
            HttpClient httpClient = HttpClient.newHttpClient();
            String url = MyUtil.getVariableAmbiente("socket_host")+"/api/sendPrint";
            Gson gson = new Gson();
            String json = gson.toJson(impresion);
            LOG.log(Level.INFO, json);
            // Configura la solicitud GET al API REST con el apikey en los headers
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(new URI(url)) // Cambia la URL por la de tu API
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build();
            
            // Envía la solicitud y maneja la respuesta
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            
            // Procesa la respuesta
            if (response.statusCode() == 200) {
                LOG.log(Level.INFO, "Petición enviada, satisfactoriamente a {0}", url);
            } else {
                LOG.log(Level.SEVERE, "No se pudo conectar al servicio: statusCode(): "+response.statusCode());
            }
        } catch (Exception ex) {
            LOG.log(Level.SEVERE, "No se pudo conectar al servicio de impresión: enviar_impresion() "+ex.getMessage());
        } 
    }
}
