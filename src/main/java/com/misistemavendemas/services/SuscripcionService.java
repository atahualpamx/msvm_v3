package com.misistemavendemas.services;

import com.misistemavendemas.entities.Empresa;
import com.misistemavendemas.entities.EmpresaSuscripcion;
import com.misistemavendemas.entities.EstatusSuscripcion;
import com.misistemavendemas.entities.PagoSuscripcion;
import com.misistemavendemas.entities.PlanVenta;
import com.misistemavendemas.entities.Usuario;
import com.misistemavendemas.util.MyUtil;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;
import jakarta.ejb.Stateless;
import jakarta.ejb.TransactionAttribute;
import jakarta.ejb.TransactionAttributeType;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;

/**
 * Reglas de suscripciones en un solo lugar: cuál es la suscripción vigente de una empresa, en qué
 * estado está, y las operaciones de renovar / cambiar plan / cambiar estatus (cada una en UNA
 * transacción, con bloqueo de la empresa para que un doble clic no duplique el cobro).
 *
 * Regla única: la suscripción VIGENTE de una empresa es la de mayor idSuscripcion (la misma que usa el login).
 */
@Stateless
public class SuscripcionService {

    /** Estado calculado a partir de fecha y estatus. */
    public enum Estado {
        SIN_SUSCRIPCION("Sin suscripción", "warning"),
        VIGENTE("Vigente", "success"),
        POR_VENCER("Por vencer", "warning"),
        EN_GRACIA("En gracia", "warning"),
        VENCIDA("Vencida", "danger"),
        INACTIVA("Suspendida/cancelada", "danger");

        private final String etiqueta;
        private final String severidad;

        Estado(String etiqueta, String severidad) {
            this.etiqueta = etiqueta;
            this.severidad = severidad;
        }

        public String getEtiqueta() {
            return etiqueta;
        }

        public String getSeveridad() {
            return severidad;
        }
    }

    public static final int DIAS_POR_VENCER = 15;
    private static final int ID_ESTATUS_ACTIVA_RESPALDO = 1;

    @PersistenceContext(unitName = "amx-corePU")
    private EntityManager em;
    @Inject
    private BitacoraService bitacoraService;

    // ---------------------------------------------------------------- consulta

    /** Suscripción vigente (la más reciente) de la empresa, o null. */
    public EmpresaSuscripcion vigente(Empresa empresa) {
        if (empresa == null) {
            return null;
        }
        List<EmpresaSuscripcion> l = em.createQuery(
                "SELECT s FROM EmpresaSuscripcion s WHERE s.idEmpresa = :e ORDER BY s.idSuscripcion DESC",
                EmpresaSuscripcion.class).setParameter("e", empresa).setMaxResults(1).getResultList();
        return l.isEmpty() ? null : l.get(0);
    }

    /** Días de gracia tras el vencimiento durante los que aún se permite entrar (AMX_SUSCRIPCION_GRACIA_DIAS, 0 por omisión). */
    public static int diasGracia() {
        try {
            return Math.max(0, Integer.parseInt(MyUtil.secreto("AMX_SUSCRIPCION_GRACIA_DIAS", false).trim()));
        } catch (Exception e) {
            return 0;
        }
    }

    /** Si es true, el login también rechaza empresas cuyo estatus no sea ACTIVA (AMX_SUSCRIPCION_ESTRICTA=true). Apagado por omisión. */
    public static boolean estrictaPorEstatus() {
        try {
            return "true".equalsIgnoreCase(MyUtil.secreto("AMX_SUSCRIPCION_ESTRICTA", false));
        } catch (Exception e) {
            return false;
        }
    }

    public static boolean esActiva(EmpresaSuscripcion s) {
        if (s == null || s.getIdEstatusSuscripcion() == null) {
            return false;
        }
        EstatusSuscripcion e = s.getIdEstatusSuscripcion();
        if (e.getNombre() != null) {
            return "ACTIVA".equalsIgnoreCase(e.getNombre().trim());
        }
        return e.getIdEstatusSuscripcion() != null && e.getIdEstatusSuscripcion() == ID_ESTATUS_ACTIVA_RESPALDO;
    }

    /** Días que faltan para vencer (negativo si ya venció); null si no hay fecha. */
    public static Long diasRestantes(EmpresaSuscripcion s) {
        if (s == null || s.getFechaVencimiento() == null) {
            return null;
        }
        return java.time.temporal.ChronoUnit.DAYS.between(LocalDate.now(), aLocalDate(s.getFechaVencimiento()));
    }

    public static Estado estado(EmpresaSuscripcion s) {
        if (s == null) {
            return Estado.SIN_SUSCRIPCION;
        }
        if (!esActiva(s)) {
            return Estado.INACTIVA;
        }
        Long d = diasRestantes(s);
        if (d == null) {
            return Estado.VIGENTE;
        }
        if (d < 0) {
            return -d <= diasGracia() ? Estado.EN_GRACIA : Estado.VENCIDA;
        }
        return d <= DIAS_POR_VENCER ? Estado.POR_VENCER : Estado.VIGENTE;
    }


    /** Aviso para mostrar al usuario (web y app): nivel "info" / "warning" / "danger" y texto. null si no hay nada que avisar. */
    public static final class Aviso {
        private final String nivel;
        private final String mensaje;

        Aviso(String nivel, String mensaje) {
            this.nivel = nivel;
            this.mensaje = mensaje;
        }

        public String getNivel() {
            return nivel;
        }

        public String getMensaje() {
            return mensaje;
        }
    }

    /**
     * Hitos: 15 y 8 días (info), 7 a 4 (aviso), 3 a 0 (urgente), y vencida dentro de la gracia (urgente).
     * Una suscripción suspendida/cancelada también avisa. Con la suscripción vigente a más de 15 días no hay aviso.
     */
    public static Aviso aviso(EmpresaSuscripcion s) {
        if (s == null) {
            return new Aviso("danger", "La empresa no tiene una suscripción registrada. Contacte a soporte.");
        }
        if (!esActiva(s)) {
            return new Aviso("danger", "La suscripción está suspendida o cancelada. Contacte a soporte.");
        }
        Long d = diasRestantes(s);
        if (d == null || d > DIAS_POR_VENCER) {
            return null;
        }
        String fecha = s.getFechaVencimiento() == null ? "" : aLocalDate(s.getFechaVencimiento()).toString();
        if (d < 0) {
            long restantes = Math.max(0, diasGracia() + d);
            return new Aviso("danger", "Su suscripción venció el " + fecha + ". Quedan " + restantes
                    + " día(s) de gracia: renueve para evitar el bloqueo del acceso.");
        }
        if (d == 0) {
            return new Aviso("danger", "Su suscripción vence HOY (" + fecha + "). Renueve para evitar interrupciones.");
        }
        String nivel = d <= 3 ? "danger" : d <= 7 ? "warning" : "info";
        return new Aviso(nivel, "Su suscripción vence en " + d + " día(s) (" + fecha + "). Realice su pago a tiempo.");
    }

    /** ¿Debe poder entrar al sistema una empresa con esta suscripción? */
    public static boolean permiteAcceso(EmpresaSuscripcion s) {
        if (s == null) {
            return false;
        }
        Estado e = estado(s);
        if (e == Estado.VENCIDA) {
            return false;
        }
        if (e == Estado.INACTIVA) {
            return !estrictaPorEstatus();
        }
        return true;
    }

    // ------------------------------------------------------------ operaciones

    /**
     * Registra un pago y renueva. La nueva vigencia es 1 mes después de lo que quede vigente
     * (si ya venció, desde hoy), salvo que se indique una fecha explícita.
     */
    @TransactionAttribute(TransactionAttributeType.REQUIRED)
    public EmpresaSuscripcion renovar(Integer idEmpresa, BigDecimal monto, String metodo, String referencia,
            String observaciones, Date nuevoVencimiento, Usuario operador) {
        if (monto == null || monto.signum() <= 0) {
            throw new IllegalArgumentException("El monto debe ser mayor a cero");
        }
        if (metodo == null || metodo.trim().isEmpty()) {
            throw new IllegalArgumentException("Indique el método de pago");
        }
        Empresa empresa = bloquearEmpresa(idEmpresa);
        EmpresaSuscripcion actual = vigente(empresa);
        if (actual == null || actual.getIdPlanVenta() == null) {
            throw new IllegalStateException("La empresa no tiene un plan asignado; asígnelo antes de renovar");
        }
        if (pagoDuplicadoReciente(actual, monto)) {
            throw new IllegalStateException("Ya se registró un pago por el mismo monto hace unos segundos");
        }

        LocalDate hoy = LocalDate.now();
        LocalDate base = aLocalDate(actual.getFechaVencimiento());
        if (base.isBefore(hoy)) {
            base = hoy;
        }
        Date vence = nuevoVencimiento != null ? nuevoVencimiento : aDate(base.plusMonths(1));
        if (!aLocalDate(vence).isAfter(hoy)) {
            throw new IllegalArgumentException("La nueva fecha de vencimiento debe ser posterior a hoy");
        }

        EmpresaSuscripcion sub = new EmpresaSuscripcion();
        sub.setIdEmpresa(empresa);
        sub.setIdPlanVenta(actual.getIdPlanVenta());
        sub.setFechaInicio(new Date());
        sub.setFechaVencimiento(vence);
        sub.setIdEstatusSuscripcion(estatusActiva());
        sub.setMontoPeriodo(monto);
        sub.setFechaRegistro(new Date());
        em.persist(sub);
        em.flush();

        PagoSuscripcion pago = new PagoSuscripcion();
        pago.setIdSuscripcion(sub);
        pago.setMonto(monto);
        pago.setFechaPago(new Date());
        pago.setMetodoPago(recortar(metodo, 50));
        pago.setReferenciaPago(recortar(referencia, 100));
        pago.setObservaciones(recortar(observaciones, 255));
        pago.setEstatusPago("APROBADO");
        em.persist(pago);
        em.flush();

        bitacoraService.registrarEnTransaccion("SUSCRIPCION_RENOVADA", "EmpresaSuscripcion", sub.getIdSuscripcion(),
                "emp=" + idEmpresa + "; vence=" + fecha(actual.getFechaVencimiento()),
                "vence=" + fecha(vence) + "; $" + monto + " " + metodo, operador);
        return sub;
    }

    /**
     * Asigna un plan. No regala tiempo: si la empresa sigue vigente conserva su fecha de vencimiento;
     * si ya había vencido (o no tenía suscripción) la nueva suscripción nace vencida hoy y queda
     * pendiente el pago para que pueda entrar.
     */
    @TransactionAttribute(TransactionAttributeType.REQUIRED)
    public EmpresaSuscripcion cambiarPlan(Integer idEmpresa, Integer idPlan, Usuario operador) {
        if (idPlan == null) {
            throw new IllegalArgumentException("Seleccione un plan");
        }
        Empresa empresa = bloquearEmpresa(idEmpresa);
        PlanVenta plan = em.find(PlanVenta.class, idPlan);
        if (plan == null) {
            throw new IllegalArgumentException("El plan seleccionado no existe");
        }
        EmpresaSuscripcion actual = vigente(empresa);
        if (actual != null && actual.getIdPlanVenta() != null
                && idPlan.equals(actual.getIdPlanVenta().getIdPlanVenta()) && esActiva(actual)) {
            throw new IllegalStateException("La empresa ya tiene ese plan");
        }

        LocalDate hoy = LocalDate.now();
        Date vence = (actual != null && actual.getFechaVencimiento() != null
                && !aLocalDate(actual.getFechaVencimiento()).isBefore(hoy))
                        ? actual.getFechaVencimiento() : aDate(hoy);

        EmpresaSuscripcion sub = new EmpresaSuscripcion();
        sub.setIdEmpresa(empresa);
        sub.setIdPlanVenta(plan);
        sub.setFechaInicio(new Date());
        sub.setFechaVencimiento(vence);
        sub.setIdEstatusSuscripcion(estatusActiva());
        sub.setMontoPeriodo(plan.getPrecioMensual() != null ? plan.getPrecioMensual() : BigDecimal.ZERO);
        sub.setFechaRegistro(new Date());
        em.persist(sub);
        em.flush();

        String antes = actual != null && actual.getIdPlanVenta() != null
                ? "plan=" + actual.getIdPlanVenta().getNombre() + "; vence=" + fecha(actual.getFechaVencimiento())
                : "sin plan";
        bitacoraService.registrarEnTransaccion("SUSCRIPCION_PLAN_CAMBIADO", "EmpresaSuscripcion", sub.getIdSuscripcion(),
                antes, "plan=" + plan.getNombre() + "; vence=" + fecha(vence), operador);
        return sub;
    }

    @TransactionAttribute(TransactionAttributeType.REQUIRED)
    public void cambiarEstatus(Integer idSuscripcion, Integer idEstatus, Usuario operador) {
        EmpresaSuscripcion s = em.find(EmpresaSuscripcion.class, idSuscripcion);
        EstatusSuscripcion nuevo = idEstatus == null ? null : em.find(EstatusSuscripcion.class, idEstatus);
        if (s == null || nuevo == null) {
            throw new IllegalArgumentException("Suscripción o estatus inválido");
        }
        String antes = s.getIdEstatusSuscripcion() != null ? s.getIdEstatusSuscripcion().getNombre() : null;
        if (s.getIdEstatusSuscripcion() != null && idEstatus.equals(s.getIdEstatusSuscripcion().getIdEstatusSuscripcion())) {
            return;
        }
        s.setIdEstatusSuscripcion(nuevo);
        em.flush();
        bitacoraService.registrarEnTransaccion("SUSCRIPCION_ESTATUS", "EmpresaSuscripcion", idSuscripcion,
                antes, nuevo.getNombre(), operador);
    }

    // ---------------------------------------------------------------- helpers

    private Empresa bloquearEmpresa(Integer idEmpresa) {
        Empresa e = idEmpresa == null ? null : em.find(Empresa.class, idEmpresa, LockModeType.PESSIMISTIC_WRITE);
        if (e == null) {
            throw new IllegalArgumentException("Empresa no encontrada");
        }
        return e;
    }

    /** Estatus "ACTIVA" buscado por nombre (id 1 si el catálogo no lo trae). */
    private EstatusSuscripcion estatusActiva() {
        List<EstatusSuscripcion> l = em.createQuery(
                "SELECT e FROM EstatusSuscripcion e WHERE UPPER(e.nombre) = 'ACTIVA'", EstatusSuscripcion.class)
                .setMaxResults(1).getResultList();
        return l.isEmpty() ? em.getReference(EstatusSuscripcion.class, ID_ESTATUS_ACTIVA_RESPALDO) : l.get(0);
    }

    private boolean pagoDuplicadoReciente(EmpresaSuscripcion actual, BigDecimal monto) {
        Date hace = new Date(System.currentTimeMillis() - 30_000L);
        Long n = em.createQuery("SELECT COUNT(p) FROM PagoSuscripcion p WHERE p.idSuscripcion.idEmpresa = :e "
                + "AND p.monto = :m AND p.fechaPago > :f", Long.class)
                .setParameter("e", actual.getIdEmpresa()).setParameter("m", monto).setParameter("f", hace)
                .getSingleResult();
        return n != null && n > 0;
    }

    private static LocalDate aLocalDate(Date d) {
        return d instanceof java.sql.Date ? ((java.sql.Date) d).toLocalDate()
                : d.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }

    private static Date aDate(LocalDate d) {
        return Date.from(d.atStartOfDay(ZoneId.systemDefault()).toInstant());
    }

    private static String fecha(Date d) {
        return d == null ? "-" : aLocalDate(d).toString();
    }

    private static String recortar(String s, int max) {
        if (s == null) {
            return null;
        }
        String t = s.trim();
        return t.length() <= max ? t : t.substring(0, max);
    }
}
