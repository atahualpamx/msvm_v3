package com.misistemavendemas.clases.mercadopago;

import com.google.gson.annotations.SerializedName;

public class PointPaymentRequest {

    private String type = "point";

    @SerializedName("external_reference")
    private String externalReference;

    @SerializedName("expiration_time")
    private String expirationTime = "PT5M";

    private Transactions transactions;
    private Config config;
    private String description;

    public PointPaymentRequest() {
    }

    public PointPaymentRequest(String externalReference, String amount, String terminalId, String description, boolean imprimeVoucher) {
        this.externalReference = externalReference;
        this.description = description;
        this.transactions = new Transactions(amount);
        this.config = new Config(terminalId);
        if(imprimeVoucher){
            this.config.getPoint().setPrintOnTerminal("seller_ticket");
        }else{
            this.config.getPoint().setPrintOnTerminal("no_ticket");
        }
        
    }

    // Getters y Setters...
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getExternalReference() { return externalReference; }
    public void setExternalReference(String externalReference) { this.externalReference = externalReference; }

    public String getExpirationTime() { return expirationTime; }
    public void setExpirationTime(String expirationTime) { this.expirationTime = expirationTime; }

    public Transactions getTransactions() { return transactions; }
    public void setTransactions(Transactions transactions) { this.transactions = transactions; }

    public Config getConfig() { return config; }
    public void setConfig(Config config) { this.config = config; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}