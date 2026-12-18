package com.misistemavendemas.bean;

import com.misistemavendemas.entities.Empresa;
import com.misistemavendemas.entities.EmpresaSuscripcion;
import com.misistemavendemas.entities.EstatusSuscripcion;
import com.misistemavendemas.entities.PagoSuscripcion;
import com.misistemavendemas.entities.PlanVenta;
import com.misistemavendemas.entities.Usuario;
import com.misistemavendemas.services.SuscripcionService;
import com.misistemavendemas.util.FacesUtil;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import jakarta.annotation.PostConstruct;
import jakarta.faces.context.ExternalContext;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.primefaces.PrimeFaces;

@ViewScoped
@Named("suscripcionBean")
public class SuscripcionBean implements Serializable {

    private static final Logger LOG = Logger.getLogger(SuscripcionBean.class.getName());

    @PersistenceContext(unitName = "amx-corePU")
    private EntityManager em;
    @Inject
    private SuscripcionService suscripcionService;
    @Inject
    private EmpresaBean empresaBean;

    private List<Empresa> lstEmpresas;
    private List<PlanVenta> lstPlanes;
    private List<EstatusSuscripcion> lstEstatusSuscripcion;
    private List<EmpresaSuscripcion> lstSuscripcionesEmpresa;

    private Empresa empresaSeleccionada;
    private PlanVenta planNuevo;
    private PagoSuscripcion nuevoPago;
    private Date fechaVencimientoPropuesta;
    private String filtroEstado;
    private Map<Integer, Long> usoUsuarios = new HashMap<>();
    private Map<Integer, Long> usoTiendas = new HashMap<>();
    private Map<Integer, Long> usoAlmacenes = new HashMap<>();
    private Map<Integer, List<PagoSuscripcion>> pagosPorSuscripcion = new HashMap<>();

    @PostConstruct
    public void init() {
        FacesContext fc = FacesContext.getCurrentInstance();
        ExternalContext ec = fc.getExternalContext();
        if (!verificarSesion(fc, ec)) {
            return; // Se detiene la ejecución del init si no hay sesión activa
        }
        cargarDatos();
    }

    public void cargarDatos() {
        try {
            // Traemos las empresas con sus suscripciones cargadas para evitar LazyInitializationException
            lstEmpresas = em.createQuery("SELECT DISTINCT e FROM Empresa e LEFT JOIN FETCH e.empresaSuscripcionList ORDER BY e.razonSocial", Empresa.class).getResultList();
            lstPlanes = em.createNamedQuery("PlanVenta.findAll", PlanVenta.class).getResultList();
            
            // Cargar el catálogo de estatus de suscripción
            lstEstatusSuscripcion = em.createQuery("SELECT est FROM EstatusSuscripcion est ORDER BY est.nombre", EstatusSuscripcion.class).getResultList();
            cargarUso();
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error al cargar listas de suscripción", e);
        }
    }

    /** Cuántos usuarios / tiendas / almacenes activos tiene cada empresa (para compararlos con los límites del plan). */
    private void cargarUso() {
        usoUsuarios = contarPorEmpresa("SELECT u.idEmpresa.idEmpresa, COUNT(u) FROM Usuario u WHERE u.baja = false AND u.idEmpresa IS NOT NULL GROUP BY u.idEmpresa.idEmpresa");
        usoTiendas = contarPorEmpresa("SELECT t.idEmpresa.idEmpresa, COUNT(t) FROM Tienda t WHERE t.baja = false AND t.idEmpresa IS NOT NULL GROUP BY t.idEmpresa.idEmpresa");
        usoAlmacenes = contarPorEmpresa("SELECT a.idTienda.idEmpresa.idEmpresa, COUNT(a) FROM Almacen a WHERE a.baja = false AND a.idTienda.idEmpresa IS NOT NULL GROUP BY a.idTienda.idEmpresa.idEmpresa");
    }

    private Map<Integer, Long> contarPorEmpresa(String jpql) {
        Map<Integer, Long> m = new HashMap<>();
        try {
            for (Object[] o : em.createQuery(jpql, Object[].class).getResultList()) {
                m.put(((Number) o[0]).intValue(), ((Number) o[1]).longValue());
            }
        } catch (Exception e) {
            LOG.log(Level.WARNING, "No se pudo calcular el uso por empresa", e);
        }
        return m;
    }

    /** "3/5" (o "3/∞"); se marca en rojo en la pantalla cuando el uso rebasa el límite. */
    public String uso(Empresa emp, String recurso) {
        EmpresaSuscripcion s = vigente(emp);
        if (emp == null || s == null || s.getIdPlanVenta() == null) {
            return "-";
        }
        long usado; int max;
        switch (recurso) {
            case "usuarios": usado = usoUsuarios.getOrDefault(emp.getIdEmpresa(), 0L); max = s.getIdPlanVenta().getMaxUsuarios(); break;
            case "tiendas": usado = usoTiendas.getOrDefault(emp.getIdEmpresa(), 0L); max = s.getIdPlanVenta().getMaxTiendas(); break;
            default: usado = usoAlmacenes.getOrDefault(emp.getIdEmpresa(), 0L); max = s.getIdPlanVenta().getMaxAlmacenes(); break;
        }
        return usado + "/" + (max == -1 ? "∞" : String.valueOf(max));
    }

    public boolean excedeLimite(Empresa emp, String recurso) {
        EmpresaSuscripcion s = vigente(emp);
        if (emp == null || s == null || s.getIdPlanVenta() == null) {
            return false;
        }
        switch (recurso) {
            case "usuarios": return excede(usoUsuarios.getOrDefault(emp.getIdEmpresa(), 0L), s.getIdPlanVenta().getMaxUsuarios());
            case "tiendas": return excede(usoTiendas.getOrDefault(emp.getIdEmpresa(), 0L), s.getIdPlanVenta().getMaxTiendas());
            default: return excede(usoAlmacenes.getOrDefault(emp.getIdEmpresa(), 0L), s.getIdPlanVenta().getMaxAlmacenes());
        }
    }

    private static boolean excede(long usado, int max) {
        return max != -1 && usado > max;
    }

    public List<PagoSuscripcion> pagosDe(EmpresaSuscripcion sub) {
        List<PagoSuscripcion> l = sub == null ? null : pagosPorSuscripcion.get(sub.getIdSuscripcion());
        return l != null ? l : new ArrayList<PagoSuscripcion>();
    }

    /**
     * Carga el historial de suscripciones de la empresa seleccionada y muestra la ventana modal.
     */
    public void prepararHistorialSuscripciones(Empresa emp) {
        this.empresaSeleccionada = emp;
        try {
            this.lstSuscripcionesEmpresa = em.createQuery(
                "SELECT s FROM EmpresaSuscripcion s WHERE s.idEmpresa = :empresa ORDER BY s.fechaInicio DESC", 
                EmpresaSuscripcion.class)
                .setParameter("empresa", emp)
                .getResultList();
            pagosPorSuscripcion = new HashMap<>();
            if (!this.lstSuscripcionesEmpresa.isEmpty()) {
                for (PagoSuscripcion pg : em.createQuery("SELECT p FROM PagoSuscripcion p WHERE p.idSuscripcion IN :subs ORDER BY p.fechaPago DESC",
                        PagoSuscripcion.class).setParameter("subs", this.lstSuscripcionesEmpresa).getResultList()) {
                    pagosPorSuscripcion.computeIfAbsent(pg.getIdSuscripcion().getIdSuscripcion(), k -> new ArrayList<>()).add(pg);
                }
            }
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error al consultar historial de suscripciones", e);
            this.lstSuscripcionesEmpresa = new ArrayList<>();
        }
        PrimeFaces.current().executeScript("PF('popHistorialSuscripciones').show();");
    }

    /** Cambia el estatus de una suscripción (con bitácora). */
    public void cambiarEstatusSuscripcion(EmpresaSuscripcion sub) {
        try {
            if (sub == null || sub.getIdEstatusSuscripcion() == null) {
                FacesUtil.addErrorMessage(null, "Estatus inválido seleccionado", "");
                return;
            }
            suscripcionService.cambiarEstatus(sub.getIdSuscripcion(),
                    sub.getIdEstatusSuscripcion().getIdEstatusSuscripcion(), usuarioActual());
            FacesUtil.addSuccessMessage(null, "Estatus de suscripción actualizado correctamente", "");
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error al actualizar estatus de suscripción", e);
            FacesUtil.addErrorMessage(null, "No se pudo actualizar el estatus", "");
        }
        cargarDatos();
    }

    public void prepararRegistroPago(Empresa emp) {
        this.empresaSeleccionada = emp;
        this.nuevoPago = new PagoSuscripcion();
        this.nuevoPago.setFechaPago(new Date());
        this.nuevoPago.setMetodoPago("TRANSFERENCIA");

        EmpresaSuscripcion subActual = suscripcionService.vigente(emp);
        this.nuevoPago.setMonto(subActual != null && subActual.getIdPlanVenta() != null
                && subActual.getIdPlanVenta().getPrecioMensual() != null
                        ? subActual.getIdPlanVenta().getPrecioMensual() : BigDecimal.ZERO);

        // Propuesta: +1 mes sobre lo que quede vigente (si ya venció, desde hoy)
        Calendar cal = Calendar.getInstance();
        if (subActual != null && subActual.getFechaVencimiento() != null && subActual.getFechaVencimiento().after(new Date())) {
            cal.setTime(subActual.getFechaVencimiento());
        }
        cal.add(Calendar.MONTH, 1);
        this.fechaVencimientoPropuesta = cal.getTime();

        PrimeFaces.current().executeScript("PF('popPago').show();");
    }

    public void registrarPagoRenovacion() {
        try {
            if (empresaSeleccionada == null || nuevoPago == null) {
                FacesUtil.addErrorMessage(null, "Seleccione una empresa", "");
                return;
            }
            suscripcionService.renovar(empresaSeleccionada.getIdEmpresa(), nuevoPago.getMonto(),
                    nuevoPago.getMetodoPago(), nuevoPago.getReferenciaPago(), nuevoPago.getObservaciones(),
                    fechaVencimientoPropuesta, usuarioActual());
            FacesUtil.addSuccessMessage(null, "Pago de renovación registrado correctamente", "");
            PrimeFaces.current().executeScript("PF('popPago').hide();");
            cargarDatos();
        } catch (IllegalArgumentException | IllegalStateException e) {
            FacesUtil.addErrorMessage(null, e.getMessage(), "");
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error al registrar pago", e);
            FacesUtil.addErrorMessage(null, "No se pudo procesar el pago", "");
        }
    }

    public void prepararCambioPlan(Empresa emp) {
        this.empresaSeleccionada = emp;
        EmpresaSuscripcion subActual = suscripcionService.vigente(emp);
        this.planNuevo = (subActual != null) ? subActual.getIdPlanVenta() : null;
        PrimeFaces.current().executeScript("PF('popPlanEmpresa').show();");
    }

    public void actualizarPlanEmpresa() {
        try {
            if (planNuevo == null || empresaSeleccionada == null) {
                FacesUtil.addErrorMessage(null, "Debe seleccionar un plan válido", "");
                return;
            }
            suscripcionService.cambiarPlan(empresaSeleccionada.getIdEmpresa(), planNuevo.getIdPlanVenta(), usuarioActual());
            FacesUtil.addSuccessMessage(null, "Plan asignado correctamente a la empresa", "");
            PrimeFaces.current().executeScript("PF('popPlanEmpresa').hide();");
            cargarDatos();
        } catch (IllegalArgumentException | IllegalStateException e) {
            FacesUtil.addErrorMessage(null, e.getMessage(), "");
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error al actualizar plan de la empresa", e);
            FacesUtil.addErrorMessage(null, "No se pudo actualizar el plan", "");
        }
    }

    // ---- Datos para el panel (misma regla que el login: la suscripción vigente es la de mayor id)

    public EmpresaSuscripcion vigente(Empresa emp) {
        if (emp == null || emp.getEmpresaSuscripcionList() == null || emp.getEmpresaSuscripcionList().isEmpty()) {
            return null;
        }
        EmpresaSuscripcion mejor = null;
        for (EmpresaSuscripcion s : emp.getEmpresaSuscripcionList()) {
            if (mejor == null || (s.getIdSuscripcion() != null && mejor.getIdSuscripcion() != null
                    && s.getIdSuscripcion() > mejor.getIdSuscripcion())) {
                mejor = s;
            }
        }
        return mejor;
    }

    public SuscripcionService.Estado estado(Empresa emp) {
        return SuscripcionService.estado(vigente(emp));
    }

    public Long diasRestantes(Empresa emp) {
        return SuscripcionService.diasRestantes(vigente(emp));
    }

    /** "12 día(s)" o "hace 3 día(s)"; vacío si no hay fecha. */
    public String textoDias(Empresa emp) {
        Long d = diasRestantes(emp);
        if (d == null) {
            return "";
        }
        return d >= 0 ? d + " día(s)" : "hace " + (-d) + " día(s)";
    }

    /** Filtro por estado para el panel (null = todas). */
    public List<Empresa> getLstEmpresasFiltradas() {
        if (lstEmpresas == null || filtroEstado == null || filtroEstado.isEmpty()) {
            return lstEmpresas;
        }
        List<Empresa> r = new ArrayList<>();
        for (Empresa e : lstEmpresas) {
            if (estado(e).name().equals(filtroEstado)) {
                r.add(e);
            }
        }
        return r;
    }

    public int contar(String estado) {
        int n = 0;
        if (lstEmpresas != null) {
            for (Empresa e : lstEmpresas) {
                if (estado(e).name().equals(estado)) {
                    n++;
                }
            }
        }
        return n;
    }

    /** Suma del precio mensual de las suscripciones que hoy dan acceso (ingreso mensual recurrente). */
    public BigDecimal getIngresoMensual() {
        BigDecimal t = BigDecimal.ZERO;
        if (lstEmpresas != null) {
            for (Empresa e : lstEmpresas) {
                EmpresaSuscripcion s = vigente(e);
                SuscripcionService.Estado st = SuscripcionService.estado(s);
                if ((st == SuscripcionService.Estado.VIGENTE || st == SuscripcionService.Estado.POR_VENCER
                        || st == SuscripcionService.Estado.EN_GRACIA)
                        && s.getIdPlanVenta() != null && s.getIdPlanVenta().getPrecioMensual() != null) {
                    t = t.add(s.getIdPlanVenta().getPrecioMensual());
                }
            }
        }
        return t;
    }

    private Usuario usuarioActual() {
        try {
            jakarta.servlet.http.HttpSession ses = (jakarta.servlet.http.HttpSession)
                    FacesContext.getCurrentInstance().getExternalContext().getSession(false);
            return ses == null ? null : (Usuario) ses.getAttribute("amxUsr");
        } catch (Exception e) {
            return null;
        }
    }

    public void editar_empresa(Empresa emp){
        this.empresaBean.editar_empresa(emp);
    }

    public void guardarEmpresaConRefresco(EmpresaBean empresaBean) {
        if (empresaBean != null) {
            empresaBean.guardar_primera_vez();
            cargarDatos(); 
        }
    }

    private boolean verificarSesion(FacesContext fc, ExternalContext ec) {
        try {
            jakarta.servlet.http.HttpSession session = (jakarta.servlet.http.HttpSession) ec.getSession(false);
            
            if ((Usuario) session.getAttribute("amxUsr") == null) {
                ec.redirect(ec.getRequestContextPath() + "/faces/index.xhtml");
                fc.responseComplete();
                return false;
            }
            return true;
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error al verificar la sesión de usuario", e);
            try {
                ec.redirect(ec.getRequestContextPath() + "/faces/index.xhtml");
                fc.responseComplete();
            } catch (Exception ex) {
                LOG.log(Level.SEVERE, null, ex);
            }
            return false;
        }
    }

    // Getters y Setters
    public List<Empresa> getLstEmpresas() {
        return lstEmpresas;
    }

    public List<PlanVenta> getLstPlanes() {
        return lstPlanes;
    }

    public List<EstatusSuscripcion> getLstEstatusSuscripcion() {
        return lstEstatusSuscripcion;
    }

    public void setLstEstatusSuscripcion(List<EstatusSuscripcion> lstEstatusSuscripcion) {
        this.lstEstatusSuscripcion = lstEstatusSuscripcion;
    }

    public List<EmpresaSuscripcion> getLstSuscripcionesEmpresa() {
        return lstSuscripcionesEmpresa;
    }

    public void setLstSuscripcionesEmpresa(List<EmpresaSuscripcion> lstSuscripcionesEmpresa) {
        this.lstSuscripcionesEmpresa = lstSuscripcionesEmpresa;
    }

    public Empresa getEmpresaSeleccionada() {
        return empresaSeleccionada;
    }

    public void setEmpresaSeleccionada(Empresa empresaSeleccionada) {
        this.empresaSeleccionada = empresaSeleccionada;
    }

    public PlanVenta getPlanNuevo() {
        return planNuevo;
    }

    public void setPlanNuevo(PlanVenta planNuevo) {
        this.planNuevo = planNuevo;
    }

    public PagoSuscripcion getNuevoPago() {
        return nuevoPago;
    }

    public void setNuevoPago(PagoSuscripcion nuevoPago) {
        this.nuevoPago = nuevoPago;
    }

    public String getFiltroEstado() {
        return filtroEstado;
    }

    public void setFiltroEstado(String filtroEstado) {
        this.filtroEstado = filtroEstado;
    }

    public Date getFechaVencimientoPropuesta() {
        return fechaVencimientoPropuesta;
    }

    public void setFechaVencimientoPropuesta(Date fechaVencimientoPropuesta) {
        this.fechaVencimientoPropuesta = fechaVencimientoPropuesta;
    }
}