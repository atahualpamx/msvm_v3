/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package com.misistemavendemas.bean;

import jakarta.inject.Named;
import jakarta.enterprise.context.RequestScoped;
import jakarta.faces.context.FacesContext;

/**
 *
 * @author fgarcia
 */
@RequestScoped
@Named("errorHandler")
public class ErrorHandlerBean {

    /**
     * Creates a new instance of ErrorHandlerBean
     */
    public ErrorHandlerBean() {
    }

    public String getStatusCode() {
        try {
            String val = String.valueOf((Integer) FacesContext.getCurrentInstance().getExternalContext().
                getRequestMap().get("jakarta.servlet.error.status_code"));
            return val;
        } catch (Exception ee) {
            return ee.getMessage();
        }
    }

    public String getMessage() {
        try {
            String val = (String) FacesContext.getCurrentInstance().getExternalContext().
                getRequestMap().get("jakarta.servlet.error.message");
            return val;
        } catch (Exception ee) {
            return ee.getMessage();
        }
    }

    public String getExceptionType() {
        try {
            String val = FacesContext.getCurrentInstance().getExternalContext().
                getRequestMap().get("jakarta.servlet.error.exception_type").toString();
            return val;
        } catch (Exception ee) {
            return ee.getMessage();
        }
    }

    public String getException() {
        try {
            String val = (String) ((Exception) FacesContext.getCurrentInstance().getExternalContext().
                    getRequestMap().get("jakarta.servlet.error.exception")).toString();
            return val;
        } catch (Exception ee) {
            return ee.getMessage();
        }
    }

    public String getRequestURI() {
        try {
            String val = (String) FacesContext.getCurrentInstance().getExternalContext().
                getRequestMap().get("jakarta.servlet.error.request_uri");
            return val;
        } catch (Exception ee) {
            return ee.getMessage();
        }
    }

    public String getServletName() {
        try {
            String val = (String) FacesContext.getCurrentInstance().getExternalContext().
                getRequestMap().get("jakarta.servlet.error.servlet_name");
            return val;
        } catch (Exception ee) {
            return ee.getMessage();
        }
    }
}
