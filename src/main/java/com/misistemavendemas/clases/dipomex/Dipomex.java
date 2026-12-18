package com.misistemavendemas.clases.dipomex;

/**
 *
 * @author UsuarioSG
 */
public class Dipomex {
    private boolean error;
    private String message;
    private CodigoPostal codigo_postal;

    public boolean isError() {
        return error;
    }

    public void setError(boolean error) {
        this.error = error;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public CodigoPostal getCodigo_postal() {
        return codigo_postal;
    }

    public void setCodigo_postal(CodigoPostal codigo_postal) {
        this.codigo_postal = codigo_postal;
    }
    
}