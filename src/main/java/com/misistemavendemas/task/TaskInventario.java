/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package com.misistemavendemas.task;

import com.misistemavendemas.entities.AlmacenProducto;
import com.misistemavendemas.entities.Inventario;
import com.misistemavendemas.entities.InventarioAlmacenProducto;
import java.math.BigDecimal;
import java.util.ArrayList;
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
public class TaskInventario {

    private Timer timer;
    private EntityManager em;
    private UserTransaction uTx;
    private Inventario inventario;
    private String codigoBarras;
    private List<InventarioAlmacenProducto> lstInventarioAlmacen;

    public TaskInventario(EntityManager em, UserTransaction uTx, Inventario inventario,
            List<InventarioAlmacenProducto> lstInventarioAlmacen, String codigoBarras) {
        timer = new Timer();
        this.em = em;
        this.uTx = uTx;
        this.inventario = inventario;
        this.lstInventarioAlmacen = lstInventarioAlmacen;
        this.codigoBarras = codigoBarras;
        timer.schedule(new TaskInventario.AgregarInventario(), 1000, 1000);
    }

    class AgregarInventario extends TimerTask {

        private final Logger LOG = Logger.getLogger(TaskInventario.AgregarInventario.class.getCanonicalName());

        @Override
        public void run() {
            try {
                Query query = em.createQuery("SELECT p FROM AlmacenProducto p "
                        + "WHERE p.baja = false AND p.codigoBarras = :codigoBarras", AlmacenProducto.class);
                query.setParameter("codigoBarras", codigoBarras);
                AlmacenProducto ap = new AlmacenProducto();
                InventarioAlmacenProducto inventarioAlmacen = new InventarioAlmacenProducto();
                ap = (AlmacenProducto) query.setMaxResults(1).getSingleResult();
                inventarioAlmacen.setIdAlmacenProducto(ap);
                if (lstInventarioAlmacen == null) {
                    lstInventarioAlmacen = new ArrayList<>();
                }
                uTx.begin();
                if (lstInventarioAlmacen.isEmpty()) {
                    inventarioAlmacen.setCantidadEnAlmacen(ap.getExistencia());
                    inventarioAlmacen.setIdAlmacenProducto(ap);
                    inventarioAlmacen.setIdInventario(inventario);
                    inventarioAlmacen.setCantidadEscaneo(BigDecimal.ONE);
                    
                    em.persist(inventarioAlmacen);                    
                } else {
                    BigDecimal cantidad = BigDecimal.ZERO;
                    int cont = 0;
                    boolean existe = false;

                    if (lstInventarioAlmacen != null) {
                        for (InventarioAlmacenProducto in : lstInventarioAlmacen) {
                            if (in != null && in.getIdAlmacenProducto() != null
                                    && in.getIdAlmacenProducto().equals(inventarioAlmacen.getIdAlmacenProducto())) {

                                existe = true;

                                // Obtención segura según si getCantidadEscaneo() devuelve BigDecimal, Number o primitivo
                                Object val = in.getCantidadEscaneo();
                                if (val instanceof BigDecimal) {
                                    cantidad = (BigDecimal) val;
                                } else if (val instanceof Number) {
                                    cantidad = BigDecimal.valueOf(((Number) val).doubleValue());
                                } else if (val != null) {
                                    cantidad = new BigDecimal(val.toString());
                                }
                                break;
                            } else {
                                cont++;
                            }
                        }
                    }

                    if (existe) {
                        inventarioAlmacen = lstInventarioAlmacen.get(cont);
                        lstInventarioAlmacen.remove(cont);
                    } else {
                        inventarioAlmacen = new InventarioAlmacenProducto();
                        inventarioAlmacen.setIdAlmacenProducto(ap);
                    }
                    inventarioAlmacen.setCantidadEnAlmacen(ap.getExistencia());                    
                    inventarioAlmacen.setCantidadEscaneo(cantidad.add(BigDecimal.ONE));
                    inventarioAlmacen.setIdInventario(inventario);
                    if (inventarioAlmacen.getIdAlmacenProducto() == null) {
                        em.persist(inventarioAlmacen);
                    } else {
                        em.merge(inventarioAlmacen);
                    }
                }
                em.flush();
                uTx.commit();
                this.cancel();
            } catch (Exception ee) {
                LOG.log(Level.SEVERE, "Ocurri\u00f3 un error en la tarea TaskInventario: {0}", ee.getMessage());
                this.cancel();
            }
        }

    }
}
