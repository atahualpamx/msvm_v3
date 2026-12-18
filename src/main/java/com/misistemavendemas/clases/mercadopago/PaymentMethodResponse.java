package com.misistemavendemas.clases.mercadopago;

public class PaymentMethodResponse {

    private String id;
    private String type;
    private Integer installments;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public Integer getInstallments() { return installments; }
    public void setInstallments(Integer installments) { this.installments = installments; }
}