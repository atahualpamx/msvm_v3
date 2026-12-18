package com.misistemavendemas.clases.skydropx.orders;

import com.misistemavendemas.clases.skydropx.quota.Address;
import com.misistemavendemas.clases.skydropx.quota.Parcel;
import java.util.List;

/**
 *
 * @author UsuarioSG
 */
public class Order {
    private Integer reference;
    private String reference_number;
    private String payment_status;
    private String total_price; // String para precios grandes o con formatos específicos
    private String merchant_store_id;
    private String headquarter_id;
    private String platform;
    private String package_type;
    private List<Parcel> parcels;
    private Address shipper_address;
    private Address recipient_address;

    public Integer getReference() {
        return reference;
    }

    public void setReference(Integer reference) {
        this.reference = reference;
    }

    public String getReference_number() {
        return reference_number;
    }

    public void setReference_number(String reference_number) {
        this.reference_number = reference_number;
    }

    public String getPayment_status() {
        return payment_status;
    }

    public void setPayment_status(String payment_status) {
        this.payment_status = payment_status;
    }

    public String getTotal_price() {
        return total_price;
    }

    public void setTotal_price(String total_price) {
        this.total_price = total_price;
    }

    public String getMerchant_store_id() {
        return merchant_store_id;
    }

    public void setMerchant_store_id(String merchant_store_id) {
        this.merchant_store_id = merchant_store_id;
    }

    public String getHeadquarter_id() {
        return headquarter_id;
    }

    public void setHeadquarter_id(String headquarter_id) {
        this.headquarter_id = headquarter_id;
    }

    public String getPlatform() {
        return platform;
    }

    public void setPlatform(String platform) {
        this.platform = platform;
    }

    public String getPackage_type() {
        return package_type;
    }

    public void setPackage_type(String package_type) {
        this.package_type = package_type;
    }

    public List<Parcel> getParcels() {
        return parcels;
    }

    public void setParcels(List<Parcel> parcels) {
        this.parcels = parcels;
    }

    public Address getShipper_address() {
        return shipper_address;
    }

    public void setShipper_address(Address shipper_address) {
        this.shipper_address = shipper_address;
    }

    public Address getRecipient_address() {
        return recipient_address;
    }

    public void setRecipient_address(Address recipient_address) {
        this.recipient_address = recipient_address;
    }
    
    
}
