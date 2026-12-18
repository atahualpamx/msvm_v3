/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package com.misistemavendemas.task;

import com.misistemavendemas.entities.Venta;
import com.misistemavendemas.entities.VentaProducto;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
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
public class TaskBajaVentaProducto {
    //private Timer timer;
    private Venta venta;
    private EntityManager em;
    private UserTransaction uTx;

    public TaskBajaVentaProducto(EntityManager em, UserTransaction uTx, Venta venta) {
        //timer = new Timer();
        this.em = em;
        this.uTx = uTx;
        this.venta = venta;
        //timer.schedule(new DarBajaVenta(), 1000, 1000);
    }
    
    public void ejecutarTarea(){
        new DarBajaVenta().run();
    }

    //Tarea1: Muestra el valor de un contador y lo incrementa
    //cuando el contador llega a 10 se desplanifica la tarea
    class DarBajaVenta extends TimerTask {
        private final Logger LOG = Logger.getLogger(DarBajaVenta.class.getCanonicalName());
        private Query query;
        private List<VentaProducto> lstVentaProducto;
        
        @Override
        public void run() {
            try {
                this.query = em.createQuery("SELECT v FROM VentaProducto v "
                        + "WHERE v.idVenta = :venta AND v.baja = false", VentaProducto.class);
                this.query.setParameter("venta", venta);
                this.lstVentaProducto = new ArrayList<>();
                this.lstVentaProducto = this.query.getResultList();
                Iterator<VentaProducto> iterator = lstVentaProducto.iterator();
                uTx.begin();
                while(iterator.hasNext()){
                    VentaProducto vp = iterator.next();
                    vp.setBaja(true);
                    em.merge(vp);
                }
                em.flush();
                uTx.commit();
                this.cancel();
            } catch (Exception ee) {
                LOG.log(Level.SEVERE, "Ocurri\u00f3 un error en la tarea: {0} TaskBajaVentaProducto", ee.getMessage());
                this.cancel();
            }
        }
    }
}
