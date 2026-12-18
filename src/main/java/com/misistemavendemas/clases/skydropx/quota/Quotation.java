package com.misistemavendemas.clases.skydropx.quota;

/**
 *
 * @author AtahualpaCreativo
 */
import java.util.List;

public class Quotation {
    private String order_id;
    private Address address_from;
    private Address address_to;
    private List<Parcel> parcels;
    private List<String> requested_carriers;

    public String getOrder_id() {
        return order_id;
    }

    public void setOrder_id(String order_id) {
        this.order_id = order_id;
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

    public List<Parcel> getParcels() {
        return parcels;
    }

    public void setParcels(List<Parcel> parcels) {
        this.parcels = parcels;
    }

    public List<String> getRequested_carriers() {
        return requested_carriers;
    }

    public void setRequested_carriers(List<String> requested_carriers) {
        this.requested_carriers = requested_carriers;
    }
}