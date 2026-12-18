package com.misistemavendemas.clases.skydropx.ship;

import java.util.List;

/**
 *
 * @author UsuarioSG
 */
public class ShipmentResponse {
    private Data data;
    private List<IncludedItem> included;

    // Getters y Setters
    public Data getData() {
        return data;
    }

    public void setData(Data data) {
        this.data = data;
    }

    public List<IncludedItem> getIncluded() {
        return included;
    }

    public void setIncluded(List<IncludedItem> included) {
        this.included = included;
    }
}
