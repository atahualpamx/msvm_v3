package com.misistemavendemas.clases.skydropx.ship;

/**
 *
 * @author UsuarioSG
 */
public class PackageAttributes extends IncludedAttributes {
    private String id; // UUID del paquete
    private String packageType; // Tipo de paquete
    private String weight; // Peso del paquete
    private String length; // Longitud del paquete
    private String width; // Ancho del paquete
    private String height; // Altura del paquete
    private String consignmentNote; // Carta porte ID
    private String trackingUrlProvider; // URL de seguimiento
    private String trackingStatus; // Estado de seguimiento
    private String trackingNumber; // Número de seguimiento
    private String labelUrl; // URL de la guía
    private String createdAt; // Fecha de creación
    private String updatedAt; // Fecha de actualización

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getPackageType() {
        return packageType;
    }

    public void setPackageType(String packageType) {
        this.packageType = packageType;
    }

    public String getWeight() {
        return weight;
    }

    public void setWeight(String weight) {
        this.weight = weight;
    }

    public String getLength() {
        return length;
    }

    public void setLength(String length) {
        this.length = length;
    }

    public String getWidth() {
        return width;
    }

    public void setWidth(String width) {
        this.width = width;
    }

    public String getHeight() {
        return height;
    }

    public void setHeight(String height) {
        this.height = height;
    }

    public String getConsignmentNote() {
        return consignmentNote;
    }

    public void setConsignmentNote(String consignmentNote) {
        this.consignmentNote = consignmentNote;
    }

    public String getTrackingUrlProvider() {
        return trackingUrlProvider;
    }

    public void setTrackingUrlProvider(String trackingUrlProvider) {
        this.trackingUrlProvider = trackingUrlProvider;
    }

    public String getTrackingStatus() {
        return trackingStatus;
    }

    public void setTrackingStatus(String trackingStatus) {
        this.trackingStatus = trackingStatus;
    }

    public String getTrackingNumber() {
        return trackingNumber;
    }

    public void setTrackingNumber(String trackingNumber) {
        this.trackingNumber = trackingNumber;
    }

    public String getLabelUrl() {
        return labelUrl;
    }

    public void setLabelUrl(String labelUrl) {
        this.labelUrl = labelUrl;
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
    
    
}
