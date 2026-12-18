package com.misistemavendemas.clases;

public class PcConfiguracion {
    private int idEmpresa;
    private String mac;
    private String apikey;
    private String nombreTienda;
    private String pcName;
    private String pcId;
    private String ticketPrintName;
    private String ticketPrintId;
    private String labelPrintName;
    private String labelPrintId;

    public String getPcId() {
        return pcId;
    }

    public void setPcId(String pcId) {
        this.pcId = pcId;
    }

    public String getApikey() {
        return apikey;
    }

    public void setApikey(String apikey) {
        this.apikey = apikey;
    }

    public String getTicketPrintName() {
        return ticketPrintName;
    }

    public void setTicketPrintName(String ticketPrintName) {
        this.ticketPrintName = ticketPrintName;
    }

    public String getTicketPrintId() {
        return ticketPrintId;
    }

    public void setTicketPrintId(String ticketPrintId) {
        this.ticketPrintId = ticketPrintId;
    }

    public String getLabelPrintName() {
        return labelPrintName;
    }

    public void setLabelPrintName(String labelPrintName) {
        this.labelPrintName = labelPrintName;
    }

    public String getLabelPrintId() {
        return labelPrintId;
    }

    public void setLabelPrintId(String labelPrintId) {
        this.labelPrintId = labelPrintId;
    }

    public int getIdEmpresa() {
        return idEmpresa;
    }

    public void setIdEmpresa(int idEmpresa) {
        this.idEmpresa = idEmpresa;
    }

    public String getMac() {
        return mac;
    }

    public void setMac(String mac) {
        this.mac = mac;
    }

    public String getNombreTienda() {
        return nombreTienda;
    }

    public void setNombreTienda(String nombreTienda) {
        this.nombreTienda = nombreTienda;
    }

    public String getPcName() {
        return pcName;
    }

    public void setPcName(String pcName) {
        this.pcName = pcName;
    }    
}