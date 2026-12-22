package com.misistemavendemas.faces;

import jakarta.faces.context.ExceptionHandler;
import jakarta.faces.context.ExceptionHandlerFactory;

/**
 * Registra en el log toda excepción no manejada de Faces antes de que el manejador AJAX de Mojarra
 * intente reiniciar la respuesta (si ya se envió parte, lanza IllegalStateException y la excepción
 * original se pierde). Se registra en faces-config.xml.
 */
public class LogExceptionHandlerFactory extends ExceptionHandlerFactory {

    public LogExceptionHandlerFactory(ExceptionHandlerFactory wrapped) {
        super(wrapped);
    }

    @Override
    public ExceptionHandler getExceptionHandler() {
        return new LogExceptionHandler(getWrapped().getExceptionHandler());
    }
}
