/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package com.misistemavendemas.task;

import java.io.Serializable;
import java.util.List;
import java.util.Timer;
import java.util.TimerTask;
import java.util.logging.Level;
import java.util.logging.Logger;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import jakarta.transaction.UserTransaction;
import com.misistemavendemas.entities.AlmacenProducto;
import com.misistemavendemas.entities.Inventario;
import com.misistemavendemas.entities.InventarioAlmacenProducto;
import java.math.BigDecimal;

/**
 *
 * @author AtahualpaMx
 */
public class TaskInventarioAlmacen implements Serializable{
    EntityManager em;
    UserTransaction uTx;
    InventarioAlmacenProducto inventarioAlmacen;
    Inventario inventario;
    AlmacenProducto ap;
    List<InventarioAlmacenProducto> lstInventarioAlmacen;
    int cantidad;
    
    public TaskInventarioAlmacen(EntityManager em, UserTransaction uTx, InventarioAlmacenProducto inventarioAlmacen, Inventario inventario, AlmacenProducto ap){
        Timer timer = new Timer();
        this.em = em;
        this.uTx = uTx;
        this.inventarioAlmacen = inventarioAlmacen;
        this.inventario = inventario;
        this.ap = ap;
        timer.schedule(new TaskInventarioAlmacen.TaskInventarioGuardar(), 1000, 10000);
    }
    
    public TaskInventarioAlmacen(EntityManager em, UserTransaction uTx, InventarioAlmacenProducto inventarioAlmacen, Inventario inventario, AlmacenProducto ap, int cantidad){
        Timer timer = new Timer();
        this.em = em;
        this.uTx = uTx;
        this.inventarioAlmacen = inventarioAlmacen;
        this.inventario = inventario;
        this.ap = ap;
        this.cantidad = cantidad;
        timer.schedule(new TaskInventarioAlmacen.TaskInventarioGuardar_2(), 1000, 10000);
    }
    
    public TaskInventarioAlmacen(EntityManager em, UserTransaction uTx, List<InventarioAlmacenProducto> lstInventarioAlmacenProducto){
        Timer timer = new Timer();
        this.em = em;
        this.uTx = uTx;
        this.lstInventarioAlmacen = lstInventarioAlmacenProducto;
        timer.schedule(new TaskInventarioAlmacen.TaskInventarioGuardar_3(), 1000, 10000);
    }
    
    class TaskInventarioGuardar extends TimerTask{ 
        private final Logger LOG = Logger.getLogger(TaskInventarioAlmacen.TaskInventarioGuardar.class.getCanonicalName());
        @Override
        public void run() {
            try{
                /** Se busca si el producto ya existe **/
                InventarioAlmacenProducto ia = new InventarioAlmacenProducto();
                Query query = em.createQuery("SELECT i FROM InventarioAlmacenProducto i "
                        + "WHERE i.baja = false AND i.idInventario = :idInventario "
                        + "AND i.idAlmacenProducto = :idAlmacenProducto", InventarioAlmacenProducto.class);
                query.setParameter("idInventario", inventario);
                query.setParameter("idAlmacenProducto", ap);
                if(query.getResultList().isEmpty()){
                    inventarioAlmacen.setCantidadEnAlmacen(ap.getExistencia());
                    inventarioAlmacen.setIdAlmacenProducto(ap);
                    inventarioAlmacen.setIdInventario(inventario);
                    inventarioAlmacen.setCantidadEscaneo(BigDecimal.ONE);
                    inventarioAlmacen.setBaja(false);
                    uTx.begin();
                    em.persist(inventarioAlmacen);
                    em.flush();
                    uTx.commit();
                }else{
                    ia = (InventarioAlmacenProducto) query.setMaxResults(1).getSingleResult();
                    ia.setCantidadEnAlmacen(ap.getExistencia());
                    ia.setIdAlmacenProducto(ap);
                    ia.setIdInventario(inventario);
                    ia.setCantidadEscaneo(ia.getCantidadEscaneo().add(BigDecimal.ONE));
                    ia.setBaja(false);
                    uTx.begin();
                    em.merge(ia);
                    em.flush();
                    uTx.commit();
                }
                this.cancel();
            }catch(Exception ee){
                LOG.log(Level.SEVERE, ee.getMessage(), ee);
                this.cancel();
            }
        }
                
    }
    
    class TaskInventarioGuardar_2 extends TimerTask{ 
        private final Logger LOG = Logger.getLogger(TaskInventarioAlmacen.TaskInventarioGuardar.class.getCanonicalName());
        @Override
        public void run() {
            try{
                InventarioAlmacenProducto ia = new InventarioAlmacenProducto();
                Query query = em.createQuery("SELECT i FROM InventarioAlmacenProducto i "
                        + "WHERE i.baja = false AND i.idInventario = :idInventario "
                        + "AND i.idAlmacenProducto = :idAlmacenProducto", InventarioAlmacenProducto.class);
                query.setParameter("idInventario", inventario);
                query.setParameter("idAlmacenProducto", ap);
                if(query.getResultList().isEmpty()){
                    inventarioAlmacen.setCantidadEnAlmacen(ap.getExistencia());
                    inventarioAlmacen.setIdAlmacenProducto(ap);
                    inventarioAlmacen.setIdInventario(inventario);
                    inventarioAlmacen.setCantidadEscaneo(BigDecimal.ONE);
                    inventarioAlmacen.setBaja(false);
                    uTx.begin();
                    em.persist(inventarioAlmacen);
                    em.flush();
                    uTx.commit();
                }else{
                    ia = (InventarioAlmacenProducto) query.setMaxResults(1).getSingleResult();
                    ia.setCantidadEnAlmacen(ap.getExistencia());
                    ia.setIdAlmacenProducto(ap);
                    ia.setIdInventario(inventario);
                    ia.setCantidadEscaneo(ia.getCantidadEscaneo().add(BigDecimal.ONE));
                    ia.setBaja(false);
                    uTx.begin();
                    em.merge(ia);
                    em.flush();
                    uTx.commit();
                }
                this.cancel();
            }catch(Exception ee){
                LOG.log(Level.SEVERE, ee.getMessage(), ee);
                this.cancel();
            }
        }
    }
    
    class TaskInventarioGuardar_3 extends TimerTask{ 
        private final Logger LOG = Logger.getLogger(TaskInventarioAlmacen.TaskInventarioGuardar.class.getCanonicalName());
        @Override
        public void run() {
            try{
                if(!lstInventarioAlmacen.isEmpty()){
                    uTx.begin();
                    for(InventarioAlmacenProducto iap : lstInventarioAlmacen){
                       try{                            
                            em.persist(iap);                            
                       }catch(Exception ex){
                           LOG.log(Level.SEVERE, ex.getMessage(), ex);
                       }
                    }
                    em.flush();
                    uTx.commit();
                }
            }catch(Exception ee){
                LOG.log(Level.SEVERE, ee.getMessage(), ee);
            }finally{
                this.cancel();
            }
        }
    }
    
}
