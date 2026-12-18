package com.misistemavendemas.util;

import java.util.logging.Level;
import java.util.logging.Logger;
import jakarta.transaction.Status;
import jakarta.transaction.UserTransaction;

/**
 * Utilidades para transacciones manuales (UserTransaction).
 */
public final class TxUtil {

    private static final Logger LOG = Logger.getLogger(TxUtil.class.getName());

    private TxUtil() {
    }

    /**
     * Revierte la transacción si quedó activa. Se llama en los catch de los métodos
     * que hacen uTx.begin(); si no hay transacción no hace nada. Nunca lanza excepción.
     */
    public static void rollback(UserTransaction uTx) {
        if (uTx == null) {
            return;
        }
        try {
            int estado = uTx.getStatus();
            if (estado != Status.STATUS_NO_TRANSACTION
                    && estado != Status.STATUS_COMMITTED
                    && estado != Status.STATUS_ROLLEDBACK) {
                uTx.rollback();
            }
        } catch (Exception ex) {
            LOG.log(Level.WARNING, "No se pudo revertir la transacción", ex);
        }
    }
}
