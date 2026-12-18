package com.misistemavendemas.clases.mercadopago;

import com.google.gson.annotations.SerializedName;

public class Config {

    private PointConfig point;

    @SerializedName("payment_method")
    private PaymentMethodConfig paymentMethod;

    public Config() {
    }

    public Config(String terminalId) {
        this.point = new PointConfig(terminalId);
        this.paymentMethod = new PaymentMethodConfig();
    }

    public PointConfig getPoint() { return point; }
    public void setPoint(PointConfig point) { this.point = point; }

    public PaymentMethodConfig getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(PaymentMethodConfig paymentMethod) { this.paymentMethod = paymentMethod; }
}