package com.misistemavendemas.clases;

import java.io.Serializable;

public class NotificacionPayload implements Serializable {
    private String mensaje;
    private int idTienda;

    public NotificacionPayload() {
    }

    // Getters y Setters
    public String getMensaje() {
        return mensaje;
    }

    public void setMensaje(String mensaje) {
        this.mensaje = mensaje;
    }

    public int getIdTienda() {
        return idTienda;
    }

    public void setIdTienda(int idTienda) {
        this.idTienda = idTienda;
    }
}
