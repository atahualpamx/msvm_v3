/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package com.misistemavendemas.task;

import com.misistemavendemas.entities.Cliente;
import com.misistemavendemas.entities.Venta;
import java.io.Serializable;
import java.util.Timer;
import java.util.TimerTask;
import java.util.logging.Level;
import java.util.logging.Logger;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import jakarta.transaction.UserTransaction;

/**
 *
 * @author AtahualpaMx
 */
public class TaskVenta implements Serializable {
    private Timer timer;
    private Venta venta;
    private EntityManager em;
    private UserTransaction uTx;

    public TaskVenta(EntityManager em, UserTransaction uTx, Venta venta) {
        timer = new Timer();
        this.em = em;
        this.uTx = uTx;
        this.venta = venta;
        timer.schedule(new GuardarVenta(), 1000, 1000);
    }

    //Tarea1: Muestra el valor de un contador y lo incrementa
    //cuando el contador llega a 10 se desplanifica la tarea
    class GuardarVenta extends TimerTask {
        private final Logger LOG = Logger.getLogger(GuardarVenta.class.getCanonicalName());
        @Override
        public void run() {
            try {
                uTx.begin();
                if(venta.getIdCliente() == null){
                    Query query = em.createQuery("SELECT c FROM Cliente c "
                            + "WHERE c.idEmpresa = :idEmpresa AND c.idPersona.nombre = :nombre", Cliente.class);
                    query.setParameter("nombre", "PÚBLICO");
                    Cliente cliente = new Cliente();
                    cliente = (Cliente) query.setMaxResults(1).getSingleResult();
                    venta.setIdCliente(cliente);
                }
                if (venta.getIdVenta() == null) {
                    em.persist(venta);
                } else {
                    em.merge(venta);
                }
                em.flush();
                uTx.commit();
                this.cancel();
            } catch (Exception ee) {
                LOG.log(Level.SEVERE, "Ocurri\u00f3 un error en la tarea: {0} TaskVenta", ee.getMessage());
                this.cancel();
            }
        }
    }
}
