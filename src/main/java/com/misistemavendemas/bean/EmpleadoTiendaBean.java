/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package com.misistemavendemas.bean;

import com.misistemavendemas.entities.Configuracion;
import java.io.Serializable;
import java.util.logging.Level;
import java.util.logging.Logger;
import jakarta.inject.Named;
import jakarta.faces.view.ViewScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.NoResultException;
import jakarta.persistence.Query;
import com.misistemavendemas.entities.Empleado;
import com.misistemavendemas.entities.EmpleadoTienda;
import com.misistemavendemas.entities.Tienda;
import com.misistemavendemas.util.MyUtil;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.ResourceBundle;
import java.util.TimeZone;
import jakarta.annotation.Resource;
import jakarta.faces.context.ExternalContext;
import jakarta.faces.context.FacesContext;
import jakarta.persistence.PersistenceContext;
import jakarta.servlet.http.HttpSession;
import jakarta.transaction.SystemException;
import jakarta.transaction.UserTransaction;

/**
 *
 * @author ATahualpa
 */
@ViewScoped
@Named("empleadoTiendaBean")
public class EmpleadoTiendaBean implements Serializable {

    private static final Logger LOG = Logger.getLogger(EmpleadoBean.class.getCanonicalName());
    @PersistenceContext(unitName = "amx-corePU")
    private EntityManager em;
    @Resource
    private UserTransaction uTx;
    ResourceBundle bundle;
    private Query query = null;
    private Empleado empleado;
    private EmpleadoTienda empleadoTienda;

    public Empleado getEmpleado() {
        return empleado;
    }

    public void setEmpleado(Empleado empleado) {
        this.empleado = empleado;
    }

    public EmpleadoTienda getEmpleadoTienda() {
        return empleadoTienda;
    }

    public void setEmpleadoTienda(EmpleadoTienda empleadoTienda) {
        this.empleadoTienda = empleadoTienda;
    }

    public EmpleadoTiendaBean() {
        this.empleadoTienda = new EmpleadoTienda();
    }

    public EmpleadoTienda cargar(Empleado empleado) {
        try {
            try {
                this.empleadoTienda = ((EmpleadoTienda) this.em.createQuery("SELECT t FROM EmpleadoTienda t "
                        + "WHERE t.baja=false AND t.idEmpleado=:idEmpleado", EmpleadoTienda.class)
                        .setParameter("idEmpleado", empleado).getSingleResult());

                return this.empleadoTienda;
            } catch (NoResultException nre) {
            }
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }

        return new EmpleadoTienda();
    }

    public void baja_empleado_tienda(EmpleadoTienda empleadoTienda) {
        try {
            uTx.begin();
            empleadoTienda.setBaja(Boolean.TRUE);
            this.em.merge(empleadoTienda);
            uTx.commit();
        } catch (Exception ee) {
            try {
                uTx.rollback();
                LOG.log(Level.SEVERE, null, ee);
            } catch (IllegalStateException ex) {
                Logger.getLogger(EmpleadoTiendaBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SecurityException ex) {
                Logger.getLogger(EmpleadoTiendaBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SystemException ex) {
                Logger.getLogger(EmpleadoTiendaBean.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }

    public void baja_empleado_tienda(Empleado empleado) {
        try {
            this.query = this.em.createQuery("SELECT e FROM EmpleadoTienda e WHERE e.baja = false "
                    + "AND e.idEmpleado = :empleado", EmpleadoTienda.class);
            this.query.setParameter("empleado", empleado);
            List<EmpleadoTienda> lstEmpTienda = new ArrayList<>();
            lstEmpTienda = this.query.getResultList();
            uTx.begin();
            for (EmpleadoTienda et : lstEmpTienda) {
                et.setBaja(true);
                this.em.merge(et);
            }
            this.em.flush();
            uTx.commit();
        } catch (Exception ee) {
            try {
                uTx.rollback();
                LOG.log(Level.SEVERE, null, ee);
            } catch (IllegalStateException ex) {
                Logger.getLogger(EmpleadoTiendaBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SecurityException ex) {
                Logger.getLogger(EmpleadoTiendaBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SystemException ex) {
                Logger.getLogger(EmpleadoTiendaBean.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }

    public String mostrarTienda(Empleado empleado) {
        String tienda = "";
        try {
            this.query = this.em.createQuery("SELECT t FROM EmpleadoTienda t WHERE t.baja = false "
                    + "AND t.idEmpleado = :idEmpleado", EmpleadoTienda.class);
            this.query.setParameter("idEmpleado", empleado);
            if (this.query.getResultList().size() > 0) {
                return ((EmpleadoTienda) this.query.getSingleResult()).getIdTienda().getNombre();
            }
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }

        return tienda;
    }

    public void guardar() {
        try {
            if (this.empleadoTienda.getIdEmpleado() == null) {
                crear();
            } else {
                actualizar();
            }
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }
    }

    private void crear() {
        try {
            uTx.begin();
            this.empleadoTienda.setIdEmpleado(this.empleado);
            /**/
            FacesContext fc = FacesContext.getCurrentInstance();
            ExternalContext ec = fc.getExternalContext();
            HttpSession session = (HttpSession) ec.getSession(false);
             /**/
            Configuracion conf = (Configuracion) session.getAttribute("configuracion");
            ZoneId mexicoCityZone = ZoneId.of("America/Mexico_City");
            ZonedDateTime currentZonedDateTime = ZonedDateTime.now(mexicoCityZone);
            LocalDateTime configurationDateTime = currentZonedDateTime.toLocalDateTime().plusHours(conf.getDiferenciahoraria());
            this.empleadoTienda.setFechaAsignacion(MyUtil.convertirToDate(configurationDateTime));
            this.empleadoTienda.setBaja(Boolean.FALSE);
            this.em.persist(this.empleadoTienda);
            this.em.flush();
            uTx.commit();
        } catch (Exception ee) {
            try {
                uTx.rollback();
            } catch (IllegalStateException ex) {
                Logger.getLogger(EmpleadoTiendaBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SecurityException ex) {
                Logger.getLogger(EmpleadoTiendaBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SystemException ex) {
                Logger.getLogger(EmpleadoTiendaBean.class.getName()).log(Level.SEVERE, null, ex);
            }
            LOG.log(Level.SEVERE, null, ee);
        }
    }

    private void actualizar() {
        try {
            uTx.begin();
            this.em.merge(this.empleadoTienda);
            uTx.commit();
        } catch (Exception ee) {
            try {
                uTx.rollback();
                LOG.log(Level.SEVERE, null, ee);
            } catch (IllegalStateException ex) {
                Logger.getLogger(EmpleadoTiendaBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SecurityException ex) {
                Logger.getLogger(EmpleadoTiendaBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SystemException ex) {
                Logger.getLogger(EmpleadoTiendaBean.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }

    public void quitar_de_tienda(EmpleadoTienda empleadoTienda) {
        try {
            uTx.begin();
            empleadoTienda.setBaja(true);
            this.em.merge(empleadoTienda);
            uTx.commit();
        } catch (Exception ee) {
            try {
                uTx.rollback();
                LOG.log(Level.SEVERE, null, ee);
            } catch (IllegalStateException ex) {
                Logger.getLogger(EmpleadoTiendaBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SecurityException ex) {
                Logger.getLogger(EmpleadoTiendaBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SystemException ex) {
                Logger.getLogger(EmpleadoTiendaBean.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }

    public List<EmpleadoTienda> cargar_empleados_por_tienda(Tienda tienda) {
        List<EmpleadoTienda> lstEmpleados = new ArrayList<>();
        try {
            this.query = this.em.createQuery("SELECT e FROM EmpleadoTienda e "
                    + "WHERE e.baja = false AND e.idTienda = :idTienda "
                    + "ORDER BY e.idEmpleado.idPersona.primerApellido, e.idEmpleado.idPersona.segundoApellido, "
                    + "e.idEmpleado.idPersona.nombre", EmpleadoTienda.class);
            this.query.setParameter("idTienda", tienda);
            lstEmpleados = this.query.getResultList();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }

        return lstEmpleados;
    }
}
