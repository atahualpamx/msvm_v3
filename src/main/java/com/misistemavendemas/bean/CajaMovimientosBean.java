package com.misistemavendemas.bean;

import com.misistemavendemas.entities.Caja;
import com.misistemavendemas.entities.CajaMovimiento;
import com.misistemavendemas.entities.Empresa;
import com.misistemavendemas.entities.TipoMovimiento;
import com.misistemavendemas.entities.Usuario;
import com.misistemavendemas.util.FacesUtil;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.ResourceBundle;
import java.util.logging.Level;
import java.util.logging.Logger;
import jakarta.annotation.PostConstruct;
import jakarta.faces.context.ExternalContext;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.servlet.http.HttpSession;
import org.primefaces.PrimeFaces;

@Named("cajaMovimientosBean")
@ViewScoped
public class CajaMovimientosBean implements Serializable {

    private static final long serialVersionUID = 1L;
    private static final Logger LOG = Logger.getLogger(CajaMovimientosBean.class.getCanonicalName());

    @PersistenceContext(unitName = "amx-corePU")
    private EntityManager em;

    // Filtros
    private Date fechaActual;
    private Caja cajaSeleccionada;
    private TipoMovimiento tipoMovimientoSeleccionado;

    // Catálogos y listados
    private List<Caja> lstCajas;
    private List<TipoMovimiento> lstTiposMovimiento;
    private List<CajaMovimiento> lstMovimientos;
    private List<Date> lstRango;

    // Totales resumidos para facilitarle la comprensión al usuario
    private double totalIngresos;
    private double totalEgresos;

    private Usuario usuario;
    private Empresa empresa;
    private ResourceBundle bundle;

    public Date getFechaActual() {
        return fechaActual;
    }

    public void setFechaActual(Date fechaActual) {
        this.fechaActual = fechaActual;
    }

    public List<Date> getLstRango() {
        return lstRango;
    }

    public void setLstRango(List<Date> lstRango) {
        this.lstRango = lstRango;
    }

    @PostConstruct
    public void init() {
        try {
            FacesContext fc = FacesContext.getCurrentInstance();
            ExternalContext ec = fc.getExternalContext();
            this.bundle = ResourceBundle.getBundle("mensaje", fc.getViewRoot().getLocale());
            HttpSession session = (HttpSession) ec.getSession(false);
            if (session != null) {
                this.usuario = (Usuario) session.getAttribute("amxUsr");
                if (this.usuario != null) {
                    this.empresa = this.usuario.getIdEmpresa();
                }
            }
            this.fechaActual = new Date();
            Calendar cal = Calendar.getInstance();
            cal.setTime(this.fechaActual);
            //cal.add(Calendar.DAY_OF_MONTH, -1);
            this.lstRango = new ArrayList<Date>();
            this.lstRango.add(cal.getTime());
            this.lstRango.add(fechaActual);
            cargarCatalogos();
            buscarMovimientos(); // Carga inicial
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error en init de CajaMovimientosBean", e);
        }
    }

    private void cargarCatalogos() {
        try {
            // Cargar cajas de la empresa activa
            if (this.empresa != null) {
                TypedQuery<Caja> qCajas = em.createQuery(
                        "SELECT c FROM Caja c WHERE c.baja = false AND c.idTienda.idEmpresa = :empresa "
                        + "ORDER BY c.idTienda.nombre, c.numeroCaja", Caja.class);
                qCajas.setParameter("empresa", this.empresa);
                this.lstCajas = qCajas.getResultList();
            } else {
                this.lstCajas = new ArrayList<>();
            }

            // Cargar tipos de movimiento
            TypedQuery<TipoMovimiento> qTipos = em.createQuery(
                    "SELECT t FROM TipoMovimiento t WHERE t.baja = false ORDER BY t.nombre", TipoMovimiento.class);
            this.lstTiposMovimiento = qTipos.getResultList();

        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error al cargar catálogos para movimientos de caja", e);
        }
    }

    public void buscarMovimientos() {
    try {
        CriteriaBuilder cb = em.getCriteriaBuilder();
        CriteriaQuery<CajaMovimiento> cq = cb.createQuery(CajaMovimiento.class);
        Root<CajaMovimiento> cm = cq.from(CajaMovimiento.class);

        List<Predicate> predicates = new ArrayList<>();

        // Filtrar por empresa activa
        if (this.empresa != null) {
            predicates.add(cb.equal(cm.get("idCaja").get("idTienda").get("idEmpresa"), this.empresa));
        }

        // Filtro seguro por rango de fechas
        if (this.lstRango != null && !this.lstRango.isEmpty()) {
            Date fecha1 = this.lstRango.get(0);
            Date fecha2 = this.lstRango.get(1);
        
            if (fecha1 != null) {
                predicates.add(cb.greaterThanOrEqualTo(cm.get("fechaMovimiento"), fecha1));
            }
            if (this.lstRango.size() > 1 && fecha2 != null) {
                // Ajustar la fecha final al último segundo del día para no perder registros recientes
                Calendar calFin = Calendar.getInstance();
                calFin.setTime(fecha2);
                calFin.set(Calendar.HOUR_OF_DAY, 23);
                calFin.set(Calendar.MINUTE, 59);
                calFin.set(Calendar.SECOND, 59);
                
                predicates.add((Predicate) cb.lessThanOrEqualTo(cm.get("fechaMovimiento"), calFin.getTime()));
            }
        }

        // Filtro por Caja
        if (cajaSeleccionada != null && cajaSeleccionada.getIdCaja() != null) {
            predicates.add(cb.equal(cm.get("idCaja"), cajaSeleccionada));
        }

        // Filtro por Tipo de Movimiento
        if (tipoMovimientoSeleccionado != null && tipoMovimientoSeleccionado.getIdTipoMovimiento() != null) {
            predicates.add(cb.equal(cm.get("idTipoMovimiento"), tipoMovimientoSeleccionado));
        }

        cq.where(predicates.toArray(new Predicate[0]));
        cq.orderBy(cb.desc(cm.get("fechaMovimiento")));

        TypedQuery<CajaMovimiento> query = em.createQuery(cq);
        this.lstMovimientos = query.getResultList();

        calcularTotales();

    } catch (Exception e) {
        LOG.log(Level.SEVERE, "Error al consultar movimientos por caja", e);
        FacesUtil.addErrorMessage(null, "Error al consultar los movimientos de caja.", "");
    }
}

    public void limpiarFiltros() {
        Calendar cal = Calendar.getInstance();
        cal.setTime(this.fechaActual);
        //cal.add(Calendar.DAY_OF_MONTH, -1);
        this.lstRango = new ArrayList<Date>();
        this.lstRango.add(cal.getTime());
        this.lstRango.add(fechaActual);
        this.cajaSeleccionada = null;
        this.tipoMovimientoSeleccionado = null;
        buscarMovimientos();
    }

    private void calcularTotales() {
        this.totalIngresos = 0.0;
        this.totalEgresos = 0.0;

        if (this.lstMovimientos != null) {
            for (CajaMovimiento m : this.lstMovimientos) {
                double dif = (m.getSaldoNuevo() != null ? m.getSaldoNuevo() : 0.0)
                        - (m.getSaldoAnterior() != null ? m.getSaldoAnterior() : 0.0);
                if (dif >= 0) {
                    this.totalIngresos += dif;
                } else {
                    this.totalEgresos += Math.abs(dif);
                }
            }
        }
    }
    
    public void mostrarMovimientos(Caja caja) {
        this.cajaSeleccionada = caja;

        // Asignar el rango por defecto (día de hoy) si no hay rango activo
        if (this.lstRango == null || this.lstRango.isEmpty()) {
            Calendar cal = Calendar.getInstance();
            this.lstRango = new ArrayList<>();
            this.lstRango.add(cal.getTime());
            this.lstRango.add(cal.getTime());
        }

        // Ejecutar la búsqueda de movimientos para la caja seleccionada
        buscarMovimientos();
        PrimeFaces.current().executeScript("PF('popMovimientosCaja').show();");
    }

    public Caja getCajaSeleccionada() {
        return cajaSeleccionada;
    }

    public void setCajaSeleccionada(Caja cajaSeleccionada) {
        this.cajaSeleccionada = cajaSeleccionada;
    }

    public TipoMovimiento getTipoMovimientoSeleccionado() {
        return tipoMovimientoSeleccionado;
    }

    public void setTipoMovimientoSeleccionado(TipoMovimiento tipoMovimientoSeleccionado) {
        this.tipoMovimientoSeleccionado = tipoMovimientoSeleccionado;
    }

    public List<Caja> getLstCajas() {
        return lstCajas;
    }

    public List<TipoMovimiento> getLstTiposMovimiento() {
        return lstTiposMovimiento;
    }

    public List<CajaMovimiento> getLstMovimientos() {
        return lstMovimientos;
    }

    public double getTotalIngresos() {
        return totalIngresos;
    }

    public double getTotalEgresos() {
        return totalEgresos;
    }
}
