package com.misistemavendemas.clases.skydropx.quota;

/**
 *
 * @author AtahualpaCreativo
 */
public class ErrorMessage {
    private String module;
    private String error_type;
    private String error_message;

    // Getters y Setters
    public String getModule() {
        return module;
    }

    public void setModule(String module) {
        this.module = module;
    }

    public String getError_type() {
        return error_type;
    }

    public void setError_type(String error_type) {
        this.error_type = error_type;
    }

    public String getError_message() {
        return error_message;
    }

    public void setError_message(String error_message) {
        this.error_message = error_message;
    }
}