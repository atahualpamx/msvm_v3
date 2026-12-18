package com.misistemavendemas.task;

import com.misistemavendemas.entities.Venta;
import com.misistemavendemas.entities.VentaProducto;
import com.misistemavendemas.entities.VentaPromocion;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import jakarta.transaction.UserTransaction;

public class TaskVentaProducto {
    private final Logger LOG = Logger.getLogger(TaskVentaProducto.class.getCanonicalName());
    private final EntityManager em;
    private final UserTransaction uTx;
    private final Venta venta;
    private final List<VentaProducto> lstVentaProducto;
    private final List<VentaPromocion> lstVentaPromocion;

    public TaskVentaProducto(EntityManager em, UserTransaction uTx, Venta venta, 
                             List<VentaProducto> lstVentaProducto, List<VentaPromocion> lstVentaPromocion) {
        this.em = em;
        this.uTx = uTx;
        this.venta = venta;
        this.lstVentaProducto = lstVentaProducto;
        this.lstVentaPromocion = lstVentaPromocion;
        // Iniciar la ejecución de forma síncrona/inmediata
        ejecutarTarea(); 
    }

    public void ejecutarTarea() {
        try {
            uTx.begin();

            // 1. Persistir/Actualizar Venta principal (Se asume que ya fue persistida una vez en VentaBean)
            em.merge(venta);

            // 2. Persistir o actualizar los productos de la venta
            // El ciclo de guardado de productos es la causa probable de las duplicaciones.
            // Para asegurar, primero, se debe hacer un 'merge' en lugar de 'persist' si ya tienen ID.
            if (lstVentaProducto != null) {
                for (VentaProducto vp : lstVentaProducto) {
                    vp.setIdVenta(venta);
                    if (vp.getIdVentaProducto() == null) {
                        em.persist(vp);
                    } else {
                        em.merge(vp);
                    }
                }
            }
            
            // 3. Limpiar promociones viejas y guardar las nuevas
            // Esto previene duplicados de VentaPromocion al llamar al Task múltiples veces.
            if (venta.getIdVenta() != null) {
                // Elimina todas las promociones existentes para esta venta
                Query deletePromo = em.createQuery("DELETE FROM VentaPromocion vp WHERE vp.idVenta = :venta");
                deletePromo.setParameter("venta", venta);
                deletePromo.executeUpdate();
            }

            if (lstVentaPromocion != null) {
                for (VentaPromocion vpromo : lstVentaPromocion) {
                    vpromo.setIdVenta(venta);
                    em.persist(vpromo); // Se guardan los nuevos objetos
                }
            }

            em.flush();
            uTx.commit();
            
            // La lógica para dar de baja productos eliminados (baja = 1) no se incluye aquí, 
            // ya que ahora VentaBean.quitar_producto lo maneja con un DELETE nativo.

        } catch (Exception ee) {
            LOG.log(Level.SEVERE, "Ocurrió un error en TaskVentaProducto: " + ee.getMessage(), ee);
            try {
                uTx.rollback();
            } catch (Exception ex) {
                LOG.log(Level.SEVERE, "Error en rollback de TaskVentaProducto: " + ex.getMessage(), ex);
            }
        }
    }
}