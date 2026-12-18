package com.misistemavendemas.clases.mercadopago;

import java.util.ArrayList;
import java.util.List;

public class Transactions {

    private List<Payment> payments;

    public Transactions() {
        this.payments = new ArrayList<>();
    }

    public Transactions(String amount) {
        this.payments = new ArrayList<>();
        this.payments.add(new Payment(amount));
    }

    public List<Payment> getPayments() {
        return payments;
    }

    public void setPayments(List<Payment> payments) {
        this.payments = payments;
    }
}