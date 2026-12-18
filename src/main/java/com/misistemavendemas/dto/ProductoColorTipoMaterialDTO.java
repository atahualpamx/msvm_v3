package com.misistemavendemas.dto;

import com.misistemavendemas.entities.ProductoColorTipoMaterial;

/**
 *
 * @author AtahualpaCreativo
 */
public class ProductoColorTipoMaterialDTO {
    private ProductoColorTipoMaterial productoColorTipoMaterial;
    private String modeloColor;
    private int anio;
    private int mes;
    private Long cantidad;

    public ProductoColorTipoMaterial getProductoColorTipoMaterial() {
        return productoColorTipoMaterial;
    }

    public void setProductoColorTipoMaterial(ProductoColorTipoMaterial productoColorTipoMaterial) {
        this.productoColorTipoMaterial = productoColorTipoMaterial;
    }

    public String getModeloColor() {
        return modeloColor;
    }

    public void setModeloColor(String modeloColor) {
        this.modeloColor = modeloColor;
    }

    public int getAnio() {
        return anio;
    }

    public void setAnio(int anio) {
        this.anio = anio;
    }

    public int getMes() {
        return mes;
    }

    public void setMes(int mes) {
        this.mes = mes;
    }

    public Long getCantidad() {
        return cantidad;
    }

    public void setCantidad(Long cantidad) {
        this.cantidad = cantidad;
    }
    
    
}
