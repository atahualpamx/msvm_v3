package com.misistemavendemas.clases.skydropx.quota;

/**
 *
 * @author AtahualpaCreativo
 */
import java.util.List;

public class Rate {
    private boolean success;
    private String id;
    private String rate_type;
    private String provider_name;
    private String provider_display_name;
    private String provider_service_name;
    private String provider_service_code;
    private String status;
    private String currency_code;
    private String cost;
    private String amount;
    private String total;
    private Integer days;
    private Boolean insurable;
    private boolean has_own_agreement;
    private String own_agreement_amount;
    private List<ExtraFee> extra_fees;
    private String zone;
    private String country_code;
    private String plan_type;
    private String packaging_type;
    private List<ErrorMessage> error_messages;
    private String weight;

    // Getters y Setters
    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getRate_type() {
        return rate_type;
    }

    public void setRate_type(String rate_type) {
        this.rate_type = rate_type;
    }

    public String getProvider_name() {
        return provider_name;
    }

    public void setProvider_name(String provider_name) {
        this.provider_name = provider_name;
    }

    public String getProvider_display_name() {
        return provider_display_name;
    }

    public void setProvider_display_name(String provider_display_name) {
        this.provider_display_name = provider_display_name;
    }

    public String getProvider_service_name() {
        return provider_service_name;
    }

    public void setProvider_service_name(String provider_service_name) {
        this.provider_service_name = provider_service_name;
    }

    public String getProvider_service_code() {
        return provider_service_code;
    }

    public void setProvider_service_code(String provider_service_code) {
        this.provider_service_code = provider_service_code;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getCurrency_code() {
        return currency_code;
    }

    public void setCurrency_code(String currency_code) {
        this.currency_code = currency_code;
    }

    public String getCost() {
        return cost;
    }

    public void setCost(String cost) {
        this.cost = cost;
    }

    public String getAmount() {
        return amount;
    }

    public void setAmount(String amount) {
        this.amount = amount;
    }

    public String getTotal() {
        return total;
    }

    public void setTotal(String total) {
        this.total = total;
    }

    public Integer getDays() {
        return days;
    }

    public void setDays(Integer days) {
        this.days = days;
    }

    public Boolean getInsurable() {
        return insurable;
    }

    public void setInsurable(Boolean insurable) {
        this.insurable = insurable;
    }

    public boolean isHas_own_agreement() {
        return has_own_agreement;
    }

    public void setHas_own_agreement(boolean has_own_agreement) {
        this.has_own_agreement = has_own_agreement;
    }

    public String getOwn_agreement_amount() {
        return own_agreement_amount;
    }

    public void setOwn_agreement_amount(String own_agreement_amount) {
        this.own_agreement_amount = own_agreement_amount;
    }

    public List<ExtraFee> getExtra_fees() {
        return extra_fees;
    }

    public void setExtra_fees(List<ExtraFee> extra_fees) {
        this.extra_fees = extra_fees;
    }

    public String getZone() {
        return zone;
    }

    public void setZone(String zone) {
        this.zone = zone;
    }

    public String getCountry_code() {
        return country_code;
    }

    public void setCountry_code(String country_code) {
        this.country_code = country_code;
    }

    public String getPlan_type() {
        return plan_type;
    }

    public void setPlan_type(String plan_type) {
        this.plan_type = plan_type;
    }

    public String getPackaging_type() {
        return packaging_type;
    }

    public void setPackaging_type(String packaging_type) {
        this.packaging_type = packaging_type;
    }

    public List<ErrorMessage> getError_messages() {
        return error_messages;
    }

    public void setError_messages(List<ErrorMessage> error_messages) {
        this.error_messages = error_messages;
    }

    public String getWeight() {
        return weight;
    }

    public void setWeight(String weight) {
        this.weight = weight;
    }
}