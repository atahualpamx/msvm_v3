/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.misistemavendemas.clases.skydropx.ship;

/**
 *
 * @author UsuarioSG
 */
public class AddressAttributes extends IncludedAttributes {
    private String id; // UUID de la dirección
    private String areaLevel1; // Estado, provincia o departamento
    private String areaLevel2; // Ciudad o municipio
    private String name; // Nombre del destinatario o remitente
    private String postalCode; // Código postal
    private String countryCode; // Código de país
    private String addressType; // Tipo de dirección
    private String street1; // Calle y número
    private String company; // Nombre de la empresa
    private String phone; // Número de teléfono
    private String email; // Correo electrónico
    private String reference; // Referencia
    private String areaLevel3; // Barrio o colonia
    private String apartmentNumber; // Número de departamento

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getAreaLevel1() {
        return areaLevel1;
    }

    public void setAreaLevel1(String areaLevel1) {
        this.areaLevel1 = areaLevel1;
    }

    public String getAreaLevel2() {
        return areaLevel2;
    }

    public void setAreaLevel2(String areaLevel2) {
        this.areaLevel2 = areaLevel2;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getPostalCode() {
        return postalCode;
    }

    public void setPostalCode(String postalCode) {
        this.postalCode = postalCode;
    }

    public String getCountryCode() {
        return countryCode;
    }

    public void setCountryCode(String countryCode) {
        this.countryCode = countryCode;
    }

    public String getAddressType() {
        return addressType;
    }

    public void setAddressType(String addressType) {
        this.addressType = addressType;
    }

    public String getStreet1() {
        return street1;
    }

    public void setStreet1(String street1) {
        this.street1 = street1;
    }

    public String getCompany() {
        return company;
    }

    public void setCompany(String company) {
        this.company = company;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getReference() {
        return reference;
    }

    public void setReference(String reference) {
        this.reference = reference;
    }

    public String getAreaLevel3() {
        return areaLevel3;
    }

    public void setAreaLevel3(String areaLevel3) {
        this.areaLevel3 = areaLevel3;
    }

    public String getApartmentNumber() {
        return apartmentNumber;
    }

    public void setApartmentNumber(String apartmentNumber) {
        this.apartmentNumber = apartmentNumber;
    }
    
    
    
}
