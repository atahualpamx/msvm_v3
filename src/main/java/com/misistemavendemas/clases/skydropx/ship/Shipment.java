package com.misistemavendemas.clases.skydropx.ship;

import com.misistemavendemas.clases.skydropx.quota.Address;
import com.misistemavendemas.clases.skydropx.quota.Package;
import java.util.List;

/**
 *
 * @author UsuarioSG
 */
public class Shipment {
    private String rate_id;
    private String printing_format;
    private Address address_from;
    private Address address_to;
    private List<Package> packages;
    private DataInfo data;

    public DataInfo getData() {
        return data;
    }

    public void setData(DataInfo data) {
        this.data = data;
    }
    

    public String getRate_id() {
        return rate_id;
    }

    public void setRate_id(String rate_id) {
        this.rate_id = rate_id;
    }

    public String getPrinting_format() {
        return printing_format;
    }

    public void setPrinting_format(String printing_format) {
        this.printing_format = printing_format;
    }

    public Address getAddress_from() {
        return address_from;
    }

    public void setAddress_from(Address address_from) {
        this.address_from = address_from;
    }

    public Address getAddress_to() {
        return address_to;
    }

    public void setAddress_to(Address address_to) {
        this.address_to = address_to;
    }

    public List<Package> getPackages() {
        return packages;
    }

    public void setPackages(List<Package> packages) {
        this.packages = packages;
    }
    
    
}
