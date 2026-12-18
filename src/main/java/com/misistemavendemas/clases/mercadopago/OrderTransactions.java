package com.misistemavendemas.clases.mercadopago;

import java.util.List;

public class OrderTransactions {

    private List<PaymentResponse> payments;

    public List<PaymentResponse> getPayments() { return payments; }
    public void setPayments(List<PaymentResponse> payments) { this.payments = payments; }
}