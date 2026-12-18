/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package com.misistemavendemas.task;

import com.misistemavendemas.entities.Caja;
import com.misistemavendemas.entities.CajaCorte;
import com.misistemavendemas.entities.CajaMovimiento;
import com.misistemavendemas.entities.TipoMovimiento;
import com.misistemavendemas.entities.Venta;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;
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

public class TaskAdministrarCaja {
    private Timer timer;
    private Venta venta;
    private CajaCorte cajaCorte;
    private EntityManager em;
    private UserTransaction uTx;
    
    public TaskAdministrarCaja(EntityManager em, UserTransaction uTx, Venta venta, CajaCorte cajaCorte){
        timer = new Timer();
        this.em = em;
        this.uTx = uTx;
        this.venta = venta;
        this.cajaCorte = cajaCorte;
        timer.schedule(new TaskAdministrarCaja.ModificarCaja(), 1000, 1000);
    }
    
    class ModificarCaja extends TimerTask{
        private final Logger LOG = Logger.getLogger(TaskAdministrarCaja.ModificarCaja.class.getCanonicalName());
        private Query query;
        
        @Override
        public void run() {
            try {
                /** Se añade efectivo al corte **/
                double montoActual = cajaCorte.getEfectivoFinal()==null?0.0:cajaCorte.getEfectivoFinal();
//                double montoAgregado = venta.getTotal();
                double montoAgregado = 0d;
                double om = venta.getOtroMonto()==null?0d:venta.getOtroMonto();
                double me = venta.getMontoEfectivo()==null?0d:venta.getMontoEfectivo();
                double ma = venta.getMontoAbonado()==null?0d:venta.getMontoAbonado();
                
                if(om ==  0 && me > 0){
                    montoAgregado = (venta.getTotal() - (venta.getMontoDevolucion()==null?0d:venta.getMontoDevolucion()));
                }else if(om > 0 && me > 0){
                    montoAgregado = venta.getMontoEfectivo() - (venta.getMontoDevolucion()==null?0d:venta.getMontoDevolucion());
                }else if(om == 0 && me == 0){ //SI NO SE REALIZÓ CUALQUIER FORMA DE PAGO
                    if(venta.getMontoDevolucion() != null){
                        if(venta.getTotal() < venta.getMontoDevolucion()){
                            if((venta.getMontoDevolucion() - venta.getTotal()) < 0){
                                montoAgregado = 0;
                            }
                        }
                    }
                } 
                
                cajaCorte.setEfectivoFinal(montoActual + montoAgregado + ma);
                uTx.begin();
                em.merge(cajaCorte);
                
                /** Se modifica el valor que hay en caja**/
                Caja caja = new Caja();
                caja = cajaCorte.getIdCaja();
                double saldo = caja.getSaldo() + montoAgregado;
                double saldoAnterior = caja.getSaldo();
                caja.setSaldo(saldo);
                em.merge(caja);
                                
                /** Se registra el movimiento de caja, es este caso, siempre será 1 (Ingreso) **/
                this.query = em.createNamedQuery("TipoMovimiento.findByIdTipoMovimiento", TipoMovimiento.class);
                this.query.setParameter("idTipoMovimiento", 1);
                TipoMovimiento tm = new TipoMovimiento();
                tm = (TipoMovimiento) this.query.getSingleResult();
                
                CajaMovimiento cm = new CajaMovimiento();
                LocalDateTime ldt = LocalDateTime.now();
                ZoneId zoneId = ZoneId.systemDefault();
                Instant instant = ldt.atZone(zoneId).toInstant();
                cm.setFechaMovimiento(Date.from(instant));
                cm.setIdUsuario(cajaCorte.getIdUsuarioInicia());
                cm.setIdTipoMovimiento(tm);
                cm.setSaldoAnterior(saldoAnterior);
                cm.setSaldoNuevo(saldo);
                cm.setIdCaja(caja);
                em.persist(cm);
                
                em.flush();
                uTx.commit();                
                this.cancel();
            } catch (Exception ee) {
                LOG.log(Level.SEVERE, "Ocurri\u00f3 un error en la tarea TaskAdministrarCaja: {0}", ee.getMessage());
                this.cancel();
            }
        }
        
    }
}
