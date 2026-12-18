package com.misistemavendemas.clases.mercadopago;

import com.google.gson.annotations.SerializedName;

public class PaymentMethodConfig {

    @SerializedName("default_type")
    private String defaultType = "credit_card";

    @SerializedName("default_installments")
    private String defaultInstallments;

    @SerializedName("installments_cost")
    private String installmentsCost;

    public PaymentMethodConfig() {
    }

    public String getDefaultType() { return defaultType; }
    public void setDefaultType(String defaultType) { this.defaultType = defaultType; }

    public String getDefaultInstallments() { return defaultInstallments; }
    public void setDefaultInstallments(String defaultInstallments) { this.defaultInstallments = defaultInstallments; }

    public String getInstallmentsCost() { return installmentsCost; }
    public void setInstallmentsCost(String installmentsCost) { this.installmentsCost = installmentsCost; }
}