package com.misistemavendemas.clases.skydropx.quota;

import com.misistemavendemas.clases.skydropx.orders.Product;
import java.util.List;

/**
 *
 * @author AtahualpaCreativo
 */
public class Package {
    private int package_number;
    private String weight;
    private String length;
    private String width;
    private String height;
    private Boolean package_protected;
    private Double declared_value;
    private String consignment_note;
    private String package_type;
    private List<Product> products;

    public Boolean getPackage_protected() {
        return package_protected;
    }

    public void setPackage_protected(Boolean package_protected) {
        this.package_protected = package_protected;
    }

    public Double getDeclared_value() {
        return declared_value;
    }

    public void setDeclared_value(Double declared_value) {
        this.declared_value = declared_value;
    }

    public String getConsignment_note() {
        return consignment_note;
    }

    public void setConsignment_note(String consignment_note) {
        this.consignment_note = consignment_note;
    }

    public String getPackage_type() {
        return package_type;
    }

    public void setPackage_type(String package_type) {
        this.package_type = package_type;
    }

    public List<Product> getProducts() {
        return products;
    }

    public void setProducts(List<Product> products) {
        this.products = products;
    }

    
    public int getPackage_number() {
        return package_number;
    }

    public void setPackage_number(int package_number) {
        this.package_number = package_number;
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
}