/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.misistemavendemas.clases;

/**
 *
 * @author UsuarioSG
 */
public class Denominacion {
    private String id;
    private String codigo;
    private double valor;
    private double cantidad;
    private String outputId;

    public Denominacion(String id, String codigo, double valor, double cantidad, String outputId) {
        this.id = id;
        this.codigo = codigo;
        this.valor = valor;
        this.cantidad = valor;
        this.outputId = outputId;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getCodigo() {
        return codigo;
    }

    public void setCodigo(String codigo) {
        this.codigo = codigo;
    }

    public double getValor() {
        return valor;
    }

    public void setValor(double valor) {
        this.valor = valor;
    }

    public double getCantidad() {
        return cantidad;
    }

    public void setCantidad(double cantidad) {
        this.cantidad = cantidad;
    }

    public String getOutputId() {
        return outputId;
    }

    public void setOutputId(String outputId) {
        this.outputId = outputId;
    }
    
    
}
