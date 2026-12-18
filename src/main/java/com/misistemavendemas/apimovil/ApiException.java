package com.misistemavendemas.apimovil;

import jakarta.ejb.ApplicationException;

/** Error de negocio del API: se traduce a {"error": codigo, "mensaje": ...} con el estado HTTP indicado. */
@ApplicationException(rollback = false)
public class ApiException extends RuntimeException {

    private final int estado;
    private final String codigo;

    public ApiException(int estado, String codigo, String mensaje) {
        super(mensaje);
        this.estado = estado;
        this.codigo = codigo;
    }

    public int getEstado() {
        return estado;
    }

    public String getCodigo() {
        return codigo;
    }
}
