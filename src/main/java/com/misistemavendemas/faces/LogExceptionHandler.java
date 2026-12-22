package com.misistemavendemas.faces;

import jakarta.faces.context.ExceptionHandler;
import jakarta.faces.context.ExceptionHandlerWrapper;
import jakarta.faces.event.ExceptionQueuedEvent;
import jakarta.faces.event.ExceptionQueuedEventContext;
import java.util.Iterator;
import java.util.logging.Level;
import java.util.logging.Logger;

public class LogExceptionHandler extends ExceptionHandlerWrapper {

    private static final Logger LOG = Logger.getLogger(LogExceptionHandler.class.getName());

    public LogExceptionHandler(ExceptionHandler wrapped) {
        super(wrapped);
    }

    @Override
    public void handle() {
        Iterator<ExceptionQueuedEvent> it = getUnhandledExceptionQueuedEvents().iterator();
        while (it.hasNext()) {
            ExceptionQueuedEventContext ctx = it.next().getContext();
            LOG.log(Level.SEVERE, "Excepción de Faces (fase " + ctx.getPhaseId() + ")", ctx.getException());
        }
        getWrapped().handle();
    }
}
