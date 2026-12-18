package com.misistemavendemas.clases.skydropx.ship;

/**
 *
 * @author UsuarioSG
 */
public class Attributes {
    private String id;
    private String declared_value; // Valor declarado del envío
    private String total;          // Costo total de la protección del envío
    private String fixed_cost;     // Costo fijo del envío
    private Double percentage;     // Costo porcentaje del envío (usamos Double ya que es de tipo "number")
    private String created_at;     // Fecha de creación de la protección
    private String updated_at;     // Fecha de actualización de la protección
    private String shipment_id;
    private String carrierName; // Nombre de la paquetería
    private String workflowStatus; // Estado del envío
    private String paymentStatus; // Estado del pago
    private String source; // Origen del envío
    private String carrierId; // UUID de la paquetería
    private String serviceId; // UUID del servicio
    private String masterTrackingNumber; // Número de rastreo
    private String createdAt; // Fecha de creación
    private String updatedAt;

    public String getCarrierName() {
        return carrierName;
    }

    public void setCarrierName(String carrierName) {
        this.carrierName = carrierName;
    }

    public String getWorkflowStatus() {
        return workflowStatus;
    }

    public void setWorkflowStatus(String workflowStatus) {
        this.workflowStatus = workflowStatus;
    }

    public String getPaymentStatus() {
        return paymentStatus;
    }

    public void setPaymentStatus(String paymentStatus) {
        this.paymentStatus = paymentStatus;
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }

    public String getCarrierId() {
        return carrierId;
    }

    public void setCarrierId(String carrierId) {
        this.carrierId = carrierId;
    }

    public String getServiceId() {
        return serviceId;
    }

    public void setServiceId(String serviceId) {
        this.serviceId = serviceId;
    }

    public String getMasterTrackingNumber() {
        return masterTrackingNumber;
    }

    public void setMasterTrackingNumber(String masterTrackingNumber) {
        this.masterTrackingNumber = masterTrackingNumber;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }

    public String getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(String updatedAt) {
        this.updatedAt = updatedAt;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getDeclared_value() {
        return declared_value;
    }

    public void setDeclared_value(String declared_value) {
        this.declared_value = declared_value;
    }

    public String getTotal() {
        return total;
    }

    public void setTotal(String total) {
        this.total = total;
    }

    public String getFixed_cost() {
        return fixed_cost;
    }

    public void setFixed_cost(String fixed_cost) {
        this.fixed_cost = fixed_cost;
    }

    public Double getPercentage() {
        return percentage;
    }

    public void setPercentage(Double percentage) {
        this.percentage = percentage;
    }

    public String getCreated_at() {
        return created_at;
    }

    public void setCreated_at(String created_at) {
        this.created_at = created_at;
    }

    public String getUpdated_at() {
        return updated_at;
    }

    public void setUpdated_at(String updated_at) {
        this.updated_at = updated_at;
    }

    public String getShipment_id() {
        return shipment_id;
    }

    public void setShipment_id(String shipment_id) {
        this.shipment_id = shipment_id;
    }
    
    
}
