/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package com.misistemavendemas.task;

import com.misistemavendemas.entities.Almacen;
import com.misistemavendemas.entities.Transferencia;
import com.misistemavendemas.entities.TransferenciaDetalle;
import com.misistemavendemas.entities.Entrada;
import com.misistemavendemas.entities.EntradaProducto;
import com.misistemavendemas.entities.TipoEntrada;
import com.misistemavendemas.entities.Usuario;
import java.text.SimpleDateFormat;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Timer;
import java.util.TimerTask;
import java.util.logging.Level;
import java.util.logging.Logger;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import com.misistemavendemas.services.InventarioService;
import jakarta.transaction.UserTransaction;

/**
 *
 * @author AtahualpaMx
 */
public class TaskEntradaTransferencia {
    private Timer timer;
    private EntityManager em;
    private UserTransaction uTx;
    private Usuario usuario;
    private InventarioService inventarioService;
    private Transferencia transferencia;
    private Almacen almacen;
    private TransferenciaDetalle detalle;
    private List<EntradaProducto> lstEntradaProducto = new ArrayList<>();
    
    
    public TaskEntradaTransferencia(EntityManager em, UserTransaction uTx,
            Usuario usuario, Transferencia transferencia, Almacen almacen,
            TransferenciaDetalle detalle, InventarioService inventarioService) {
        timer = new Timer();
        this.em = em;
        this.uTx = uTx;
        this.usuario = usuario;
        this.inventarioService = inventarioService;
        this.transferencia = transferencia;
        this.almacen = almacen;
        this.detalle = detalle;
        timer.schedule(new TaskEntradaTransferencia.GenerarEntrada(), 1000, 1000);
    }
    
    class GenerarEntrada extends TimerTask{
        @Override
        public void run() {
            try{
                // Solo el renglón que se está recibiendo. Antes se leían TODOS los renglones de la
                // transferencia, así que cada clic volvía a dar entrada a los demás productos.
                List<TransferenciaDetalle> lstDevDet = new ArrayList<>();
                lstDevDet.add(detalle);
                LocalDateTime ldt = LocalDateTime.now();
                ZoneId zoneId = ZoneId.systemDefault();
                Instant instant = ldt.atZone(zoneId).toInstant();
                Entrada entrada = new Entrada();
                uTx.begin();
                for(TransferenciaDetalle dt : lstDevDet){
                    entrada.setIdEmpresa(almacen.getIdTienda().getIdEmpresa());
                    entrada.setIdAlmacen(almacen);
                    entrada.setFechaRecepcion(Date.from(instant));
                    entrada.setMontoSubtotal(0d);
                    entrada.setIncluyeIVA(false);
                    entrada.setMontoTotal(0d);
                    entrada.setIncluyeDescuento(false);
                    entrada.setACredito(false);
                    entrada.setIdUsuario(usuario);
                    entrada.setFechaMovimiento(Date.from(instant));
                    entrada.setMigrado(true);
                    entrada.setBaja(false);
                    buscarConsecutivo(entrada);                    
                    em.persist(entrada);
                    guardar_entrada_producto(entrada, dt);
                }
                em.flush();
                uTx.commit();
                inventarioService.ingresarPorEntrada(entrada, lstEntradaProducto, usuario);
                
                this.cancel();
            }catch(Exception ee){
                Logger.getLogger(GenerarEntrada.class.getCanonicalName()).log(Level.SEVERE, ee.getMessage());
                this.cancel();
            }
        }
        
        private void guardar_entrada_producto(Entrada entrada, TransferenciaDetalle dt){
            try{
                EntradaProducto ep = new EntradaProducto();
                ep.setIdEntrada(entrada);
                ep.setIdProductoColorTipoMaterial(dt.getIdAlmacenProducto().getIdProductoColorTipoMaterial());
                ep.setIdTalla(dt.getIdAlmacenProducto().getIdTalla());
                ep.setCantidad(dt.getCantidad());
                ep.setCodigoBarras(dt.getIdAlmacenProducto().getCodigoBarras());
                ep.setCostoProducto(0d);
                ep.setBaja(false);
                em.persist(ep);                
                lstEntradaProducto.add(ep);
            }catch(Exception ee){
                Logger.getLogger(GenerarEntrada.class.getCanonicalName()).log(Level.SEVERE, ee.getMessage());
            }
        }
        
        private void buscarConsecutivo(Entrada entrada) {
        try {
            Query query;
            TipoEntrada te = new TipoEntrada();
            query = em.createQuery("SELECT t FROM TipoEntrada t WHERE t.baja = false "
                    + "AND t.idEmpresa = :idEmpresa AND t.codigo = :codigo", TipoEntrada.class)
                    .setParameter("codigo", "T")
                    .setParameter("idEmpresa", entrada.getIdEmpresa());
            te = (TipoEntrada) query.getSingleResult();
            entrada.setIdTipoEntrada(te);
            LocalDateTime ldt = LocalDateTime.now();
                ZoneId zoneId = ZoneId.systemDefault();
                Instant instant = ldt.atZone(zoneId).toInstant();
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy");
            Date fa = Date.from(instant);
            String year = sdf.format(fa);
            int consecutivo = 0;
            Entrada ent = new Entrada();
            query = em.createQuery("SELECT e FROM Entrada e WHERE e.baja = false "
                    + "AND e.idEmpresa = :idEmpresa AND e.idTipoEntrada = :idTipoEntrada "
                    + "AND e.anio = :anio ORDER BY e.idEntrada DESC", Entrada.class);
            query.setParameter("idEmpresa", entrada.getIdEmpresa());
            query.setParameter("idTipoEntrada", entrada.getIdTipoEntrada());
            query.setParameter("anio", Integer.parseInt(year));
            try {
                ent = (Entrada) query.setMaxResults(1).getResultList().get(0);
            } catch (Exception ee) {
            }

            if (ent.getIdEntrada() == null) {
                consecutivo = 1;
            } else {
                consecutivo = ent.getConsecutivo() + 1;
            }
            entrada.setAnio(Integer.parseInt(year));
            entrada.setConsecutivo(consecutivo);
        } catch (Exception ee) {
            Logger.getLogger(GenerarEntrada.class.getCanonicalName()).log(Level.SEVERE, ee.getMessage());
        }
    }
    }
}
