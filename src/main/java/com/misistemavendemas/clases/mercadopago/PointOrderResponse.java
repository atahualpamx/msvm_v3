package com.misistemavendemas.clases.mercadopago;

import com.google.gson.annotations.SerializedName;

public class PointOrderResponse {

    private String id;
    private String type;

    @SerializedName("processing_mode")
    private String processingMode;

    @SerializedName("external_reference")
    private String externalReference;

    private String description;

    @SerializedName("expiration_time")
    private String expirationTime;

    @SerializedName("country_code")
    private String countryCode;

    @SerializedName("user_id")
    private String userId;

    private String status;

    @SerializedName("status_detail")
    private String statusDetail;

    private String currency;

    @SerializedName("created_date")
    private String createdDate;

    @SerializedName("last_updated_date")
    private String lastUpdatedDate;

    @SerializedName("integration_data")
    private IntegrationData integrationData;

    private Config config;
    private OrderTransactions transactions;

    // Getters y Setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getProcessingMode() { return processingMode; }
    public void setProcessingMode(String processingMode) { this.processingMode = processingMode; }

    public String getExternalReference() { return externalReference; }
    public void setExternalReference(String externalReference) { this.externalReference = externalReference; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getExpirationTime() { return expirationTime; }
    public void setExpirationTime(String expirationTime) { this.expirationTime = expirationTime; }

    public String getCountryCode() { return countryCode; }
    public void setCountryCode(String countryCode) { this.countryCode = countryCode; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getStatusDetail() { return statusDetail; }
    public void setStatusDetail(String statusDetail) { this.statusDetail = statusDetail; }

    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }

    public String getCreatedDate() { return createdDate; }
    public void setCreatedDate(String createdDate) { this.createdDate = createdDate; }

    public String getLastUpdatedDate() { return lastUpdatedDate; }
    public void setLastUpdatedDate(String lastUpdatedDate) { this.lastUpdatedDate = lastUpdatedDate; }

    public IntegrationData getIntegrationData() { return integrationData; }
    public void setIntegrationData(IntegrationData integrationData) { this.integrationData = integrationData; }

    public Config getConfig() { return config; }
    public void setConfig(Config config) { this.config = config; }

    public OrderTransactions getTransactions() { return transactions; }
    public void setTransactions(OrderTransactions transactions) { this.transactions = transactions; }
}