package com.misistemavendemas.clases.mercadopago;

import com.google.gson.annotations.SerializedName;
import java.math.BigDecimal;

public class PaymentResponse {

    private String id;
    private BigDecimal amount;

    @SerializedName("paid_amount")
    private BigDecimal paidAmount;

    @SerializedName("reference_id")
    private String referenceId;

    private String status;

    @SerializedName("status_detail")
    private String statusDetail;

    @SerializedName("payment_method")
    private PaymentMethodResponse paymentMethod;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }

    public BigDecimal getPaidAmount() { return paidAmount; }
    public void setPaidAmount(BigDecimal paidAmount) { this.paidAmount = paidAmount; }

    public String getReferenceId() { return referenceId; }
    public void setReferenceId(String referenceId) { this.referenceId = referenceId; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getStatusDetail() { return statusDetail; }
    public void setStatusDetail(String statusDetail) { this.statusDetail = statusDetail; }

    public PaymentMethodResponse getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(PaymentMethodResponse paymentMethod) { this.paymentMethod = paymentMethod; }
}