package com.misistemavendemas.dto;

import java.io.Serializable;

public class StockCriticoDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private String almacenNombre;
    private String claveProducto;
    private String marcaNombre;
    private String colorNombre;
    private String tallaMex;
    private Double cantidadMinima;
    private Double existencia;
    private Double cantidadMaxima;
    private String estatus;

    // Constructor vacío
    public StockCriticoDTO() {
    }

    // Constructor con parámetros
    public StockCriticoDTO(String almacenNombre, String claveProducto, String marcaNombre, 
                           String colorNombre, String tallaMex, Double cantidadMinima, 
                           Double existencia, Double cantidadMaxima, String estatus) {
        this.almacenNombre = almacenNombre;
        this.claveProducto = claveProducto;
        this.marcaNombre = marcaNombre;
        this.colorNombre = colorNombre;
        this.tallaMex = tallaMex;
        this.cantidadMinima = cantidadMinima;
        this.existencia = existencia;
        this.cantidadMaxima = cantidadMaxima;
        this.estatus = estatus;
    }

    // Getters y Setters
    public String getAlmacenNombre() {
        return almacenNombre;
    }

    public void setAlmacenNombre(String almacenNombre) {
        this.almacenNombre = almacenNombre;
    }

    public String getClaveProducto() {
        return claveProducto;
    }

    public void setClaveProducto(String claveProducto) {
        this.claveProducto = claveProducto;
    }

    public String getMarcaNombre() {
        return marcaNombre;
    }

    public void setMarcaNombre(String marcaNombre) {
        this.marcaNombre = marcaNombre;
    }

    public String getColorNombre() {
        return colorNombre;
    }

    public void setColorNombre(String colorNombre) {
        this.colorNombre = colorNombre;
    }

    public String getTallaMex() {
        return tallaMex;
    }

    public void setTallaMex(String tallaMex) {
        this.tallaMex = tallaMex;
    }

    public Double getCantidadMinima() {
        return cantidadMinima;
    }

    public void setCantidadMinima(Double cantidadMinima) {
        this.cantidadMinima = cantidadMinima;
    }

    public Double getExistencia() {
        return existencia;
    }

    public void setExistencia(Double existencia) {
        this.existencia = existencia;
    }

    public Double getCantidadMaxima() {
        return cantidadMaxima;
    }

    public void setCantidadMaxima(Double cantidadMaxima) {
        this.cantidadMaxima = cantidadMaxima;
    }

    public String getEstatus() {
        return estatus;
    }

    public void setEstatus(String estatus) {
        this.estatus = estatus;
    }
}