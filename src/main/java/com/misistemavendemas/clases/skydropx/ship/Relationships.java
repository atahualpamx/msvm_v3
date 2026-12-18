package com.misistemavendemas.clases.skydropx.ship;

import com.misistemavendemas.clases.skydropx.quota.Address;

/**
 *
 * @author UsuarioSG
 */
public class Relationships {
    private Packages packages;
    private AddressTo addressFrom;
    private AddressFrom addressTo;

    public Packages getPackages() {
        return packages;
    }

    public void setPackages(Packages packages) {
        this.packages = packages;
    }

    public AddressTo getAddressFrom() {
        return addressFrom;
    }

    public void setAddressFrom(AddressTo addressFrom) {
        this.addressFrom = addressFrom;
    }

    public AddressFrom getAddressTo() {
        return addressTo;
    }

    public void setAddressTo(AddressFrom addressTo) {
        this.addressTo = addressTo;
    }
}
