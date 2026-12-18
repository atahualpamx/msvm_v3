/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package com.misistemavendemas.task;

import java.io.Serializable;
import java.util.Timer;
import java.util.TimerTask;
import java.util.logging.Level;
import java.util.logging.Logger;
import jakarta.persistence.EntityManager;
import com.misistemavendemas.entities.Entrada;
import com.misistemavendemas.entities.ImpresionEtiquetas;
import com.misistemavendemas.views.VImpresionEtiquetas;
import java.util.ArrayList;
import java.util.List;
import jakarta.persistence.Query;
import jakarta.transaction.UserTransaction;

/**
 *
 * @author fgarcia
 */
public class TaskEtiquetas implements Serializable {

    private Timer timer;
    private int cont = 0;
    private Entrada entrada;
    private EntityManager em;
    private UserTransaction uTx;

    public TaskEtiquetas() {

    }

    public TaskEtiquetas(Entrada entrada, EntityManager em, UserTransaction uTx) {
        timer = new Timer();
        this.entrada = entrada;
        this.em = em;
        this.uTx = uTx;
        timer.schedule(new MigrarListado(), 1000, 10000);
    }

    //Tarea1: Muestra el valor de un contador y lo incrementa
    //cuando el contador llega a 10 se desplanifica la tarea
    class MigrarListado extends TimerTask {
        private final Logger LOG = Logger.getLogger(MigrarListado.class.getCanonicalName());

        public void run() {
            /**
             * Codigo aqui
             */
            LOG.log(Level.INFO, "*** INICIA LA TAREA ***");
            try {
                LOG.log(Level.INFO, "*** Lectura de la Lista EntradaProducto ***");
                Query query = em.createQuery("SELECT v FROM VImpresionEtiquetas v "
                        + "WHERE v.idEntrada = :idEntrada ", VImpresionEtiquetas.class);
                query.setParameter("idEntrada", entrada.getIdEntrada());
                List<VImpresionEtiquetas> lstEtiquetas = new ArrayList<>();
                lstEtiquetas = query.getResultList();
                uTx.begin();
                for(VImpresionEtiquetas et : lstEtiquetas){
                    for(int i=et.getCantidad(); i >= 1; i--){
                        ImpresionEtiquetas ie = new ImpresionEtiquetas();
                        ie.setTienda(et.getTienda());
                        ie.setMarca(et.getMarca());
                        ie.setColor(et.getColor());
                        ie.setModelo(et.getModelo());
                        ie.setCodigoBarras(et.getCodigoBarras());
                        ie.setTalla(et.getMex());
                        ie.setLogArchivo(et.getLogoArchivo());
                        ie.setIdEntrada(entrada);
                        em.persist(ie);                        
                    }                    
                }
                em.flush();
                uTx.commit();
                LOG.log(Level.INFO, "*** Se migraron todos los productos para generar las etiquetas ***");
                this.cancel();
            } catch (Exception ee) {
                LOG.log(Level.SEVERE, "Ocurri\u00f3 un error en la tarea: {0} TaskEtiquetas", ee.getMessage());
                this.cancel();
            }
        }
    }
}
