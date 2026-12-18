package com.misistemavendemas.clases.skydropx.quota;

/**
 *
 * @author AtahualpaCreativo
 */
import java.util.List;

public class QuotationResponse {
    private String id;
    private QuotationScope quotation_scope;
    private boolean is_completed;
    private List<Rate> rates;
    private List<Package> packages;

    // Getters y Setters
    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public QuotationScope getQuotation_scope() {
        return quotation_scope;
    }

    public void setQuotation_scope(QuotationScope quotation_scope) {
        this.quotation_scope = quotation_scope;
    }

    public boolean isIs_completed() {
        return is_completed;
    }

    public void setIs_completed(boolean is_completed) {
        this.is_completed = is_completed;
    }

    public List<Rate> getRates() {
        return rates;
    }

    public void setRates(List<Rate> rates) {
        this.rates = rates;
    }

    public List<Package> getPackages() {
        return packages;
    }

    public void setPackages(List<Package> packages) {
        this.packages = packages;
    }
}