/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package com.misistemavendemas.task;

import com.misistemavendemas.entities.Caja;
import com.misistemavendemas.entities.CajaCorte;
import java.util.Date;
import java.util.Timer;
import java.util.TimerTask;
import java.util.logging.Level;
import java.util.logging.Logger;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import jakarta.transaction.UserTransaction;
import com.misistemavendemas.entities.CajaMovimiento;
import com.misistemavendemas.entities.TipoMovimiento;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

/**
 *
 * @author AtahualpaMx
 */

public class TaskCaja {
    private Timer timer;
    private EntityManager em;
    private UserTransaction uTx;
    private CajaCorte cajaCorte;
    
    public TaskCaja(EntityManager em, UserTransaction uTx, CajaCorte cajaCorte){
        timer = new Timer();
        this.em = em;
        this.uTx = uTx;
        this.cajaCorte = cajaCorte;
        timer.schedule(new TaskCaja.ModificarCaja(), 1000, 1000);
    }
    
    class ModificarCaja extends TimerTask{
        private Query query;
        private final Logger LOG = Logger.getLogger(TaskCaja.ModificarCaja.class.getCanonicalName());        
        @Override
        public void run() {
            try {
                Caja caja = cajaCorte.getIdCaja();
                double saldoAnterior = caja.getSaldo();
                double saldoFinal = cajaCorte.getQuedaEnCaja();
                caja.setSaldo(saldoFinal);
                
                LocalDateTime ldt = LocalDateTime.now();
                ZoneId zoneId = ZoneId.systemDefault();
                Instant instant = ldt.atZone(zoneId).toInstant();
                
                caja.setFechaModificacion(Date.from(instant));
                uTx.begin();
                em.merge(caja);
                
//                /** Se agrega a la bitácora */
//                Gson gson = new Gson();
//                String json = gson.toJson(cajaCorte);
//                new TaskBitacora(em, uTx, json, "VENTA", 
//                        "Se guarda corte de caja", cajaCorte.getIdUsuarioTermina());
                /** Se registra el movimiento **/
                /** Se registra el movimiento de caja, es este caso, siempre será 3 (Ingreso) **/
                this.query = em.createNamedQuery("TipoMovimiento.findByIdTipoMovimiento", TipoMovimiento.class);
                this.query.setParameter("idTipoMovimiento", 3);
                TipoMovimiento tm = new TipoMovimiento();
                tm = (TipoMovimiento) this.query.getSingleResult();
                
                CajaMovimiento cm = new CajaMovimiento();
                cm.setFechaMovimiento(Date.from(instant));
                cm.setIdUsuario(cajaCorte.getIdUsuarioTermina());
                cm.setIdTipoMovimiento(tm);
                cm.setSaldoAnterior(saldoAnterior);
                cm.setSaldoNuevo(saldoFinal);
                cm.setIdCaja(caja);
                em.persist(cm);
                
                em.flush();
                uTx.commit();
                
                /** Se agrega a la bitácora */
//                gson = new Gson();
//                json = gson.toJson(cm);
//                new TaskBitacora(em, uTx, json, "VENTA", 
//                        "Se guarda corte de caja", cm.getIdUsuario());
                this.cancel();
            } catch (Exception ee) {
                LOG.log(Level.SEVERE, "Ocurri\u00f3 un error en la tarea TaskCaja: {0}", ee.getMessage());
                this.cancel();
            }
        }
        
    }
}
