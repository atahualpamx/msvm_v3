package com.misistemavendemas.services;

import jakarta.ejb.ApplicationException;

/**
 * Se lanza cuando un movimiento dejaría la existencia en negativo y la configuración
 * (AMX_PERMITIR_STOCK_NEGATIVO=false) no lo permite. Revierte la transacción en curso.
 */
@ApplicationException(rollback = true)
public class ExistenciaInsuficienteException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public ExistenciaInsuficienteException(String message) {
        super(message);
    }
}
