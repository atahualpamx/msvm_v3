package com.misistemavendemas.clases.mercadopago;

import com.google.gson.annotations.SerializedName;

public class IntegrationData {

    @SerializedName("application_id")
    private String applicationId;

    public String getApplicationId() { return applicationId; }
    public void setApplicationId(String applicationId) { this.applicationId = applicationId; }
}