package com.misistemavendemas.clases.skydropx.quota;

/**
 *
 * @author AtahualpaCreativo
 */
import java.util.List;

public class QuotationScope {
    private List<String> found_carriers;
    private String carriers_scoped_to;
    private List<String> not_found_carriers;

    // Getters y Setters
    public List<String> getFound_carriers() {
        return found_carriers;
    }

    public void setFound_carriers(List<String> found_carriers) {
        this.found_carriers = found_carriers;
    }

    public String getCarriers_scoped_to() {
        return carriers_scoped_to;
    }

    public void setCarriers_scoped_to(String carriers_scoped_to) {
        this.carriers_scoped_to = carriers_scoped_to;
    }

    public List<String> getNot_found_carriers() {
        return not_found_carriers;
    }

    public void setNot_found_carriers(List<String> not_found_carriers) {
        this.not_found_carriers = not_found_carriers;
    }
}