package com.misistemavendemas.dto;

import java.math.BigDecimal;

/**
 *
 * @author AtahualpaCreativo
 */
public class ResumenProductoDTO {
    private Integer nota;
    private String clave;
    private String marca;
    private String color;
    private String talla;
    private String formaPago;
    private Integer cantidadTotal;
    private BigDecimal montoTotal;

    public ResumenProductoDTO(String clave, String marca, String color, String talla, Integer cantidadTotal, BigDecimal montoTotal, Integer nota, String formaPago) {
        this.nota = nota;
        this.clave = clave;
        this.marca = marca;
        this.color = color;
        this.talla = talla;
        this.cantidadTotal = cantidadTotal;
        this.montoTotal = montoTotal;
        this.formaPago = formaPago;
    }

    public Integer getNota() {
        return nota;
    }

    public void setNota(Integer nota) {
        this.nota = nota;
    }

    public String getClave() {
        return clave;
    }

    public void setClave(String clave) {
        this.clave = clave;
    }

    public String getMarca() {
        return marca;
    }

    public void setMarca(String marca) {
        this.marca = marca;
    }

    public String getColor() {
        return color;
    }

    public void setColor(String color) {
        this.color = color;
    }

    public String getTalla() {
        return talla;
    }

    public void setTalla(String talla) {
        this.talla = talla;
    }

    public Integer getCantidadTotal() {
        return cantidadTotal;
    }

    public void setCantidadTotal(Integer cantidadTotal) {
        this.cantidadTotal = cantidadTotal;
    }

    public BigDecimal getMontoTotal() {
        return montoTotal;
    }

    public void setMontoTotal(BigDecimal montoTotal) {
        this.montoTotal = montoTotal;
    }

    public String getFormaPago() {
        return formaPago;
    }

    public void setFormaPago(String formaPago) {
        this.formaPago = formaPago;
    }    
}
