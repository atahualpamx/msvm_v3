/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package com.misistemavendemas.bean;

import com.misistemavendemas.clases.AmxPrintConf;
import com.misistemavendemas.entities.ConfiguracionTerminalPago;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import jakarta.annotation.PostConstruct;
import jakarta.inject.Named;
import jakarta.faces.view.ViewScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import com.misistemavendemas.entities.Empresa;
import com.misistemavendemas.util.FacesUtil;
import java.util.ResourceBundle;
import jakarta.faces.context.ExternalContext;
import jakarta.faces.context.FacesContext;
import jakarta.servlet.http.HttpSession;
import com.misistemavendemas.entities.Contacto;
import com.misistemavendemas.entities.Tienda;
import com.misistemavendemas.entities.TiendaDispositivo;
import com.misistemavendemas.entities.Usuario;
import com.misistemavendemas.services.MercadoPagoPointService;
import jakarta.annotation.Resource;
import jakarta.inject.Inject;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.SystemException;
import jakarta.transaction.UserTransaction;
import com.misistemavendemas.util.MyUtil;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import org.primefaces.PrimeFaces;
import org.primefaces.shaded.json.JSONObject;

/**
 *
 * @author ATahualpa
 */
@ViewScoped
@Named("tiendaBean")
public class TiendaBean implements Serializable {

    private static final Logger LOG = Logger.getLogger(TiendaBean.class.getCanonicalName());
    @jakarta.inject.Inject
    private com.misistemavendemas.services.BitacoraService bitacoraService;
    @PersistenceContext(unitName = "amx-corePU")
    private EntityManager em;
    @Resource
    private UserTransaction uTx;
    @Inject
    private ContactoBean contactoBean;
    @Inject
    private CajaBean cajaBean;
    @Inject
    private ImpresionBean impresionBean;
    ResourceBundle bundle;
    private Query query = null;
    private Empresa empresa;
    private Tienda tienda;
    private TiendaDispositivo tiendaDispositivo;
    private List<Tienda> lstTienda;
    private List<TiendaDispositivo> lstTiendaDispositivos;
    private ConfiguracionTerminalPago configuracionTerminalPago;
    private MercadoPagoPointService mpPointService = new MercadoPagoPointService();
    private Map<Integer, String> mapaModoTerminal = new HashMap<>();

    public Map<Integer, String> getMapaModoTerminal() {
        return mapaModoTerminal;
    }

    public ConfiguracionTerminalPago getConfiguracionTerminalPago() {
        return configuracionTerminalPago;
    }

    public void setConfiguracionTerminalPago(ConfiguracionTerminalPago configuracionTerminalPago) {
        this.configuracionTerminalPago = configuracionTerminalPago;
    }

    public List<ConfiguracionTerminalPago> getLstTerminalesPago() {
        return lstTerminalesPago;
    }

    public void setLstTerminalesPago(List<ConfiguracionTerminalPago> lstTerminalesPago) {
        this.lstTerminalesPago = lstTerminalesPago;
    }
    private List<ConfiguracionTerminalPago> lstTerminalesPago;

    public List<TiendaDispositivo> getLstTiendaDispositivos() {
        return lstTiendaDispositivos;
    }

    public void setLstTiendaDispositivos(List<TiendaDispositivo> lstTiendaDispositivos) {
        this.lstTiendaDispositivos = lstTiendaDispositivos;
    }

    public TiendaDispositivo getTiendaDispositivo() {
        return tiendaDispositivo;
    }

    public void setTiendaDispositivo(TiendaDispositivo tiendaDispositivo) {
        this.tiendaDispositivo = tiendaDispositivo;
    }

    public Empresa getEmpresa() {
        return empresa;
    }

    public void setEmpresa(Empresa empresa) {
        this.empresa = empresa;
    }

    public Tienda getTienda() {
        return tienda;
    }

    public void setTienda(Tienda tienda) {
        this.tienda = tienda;
    }

    public List<Tienda> getLstTienda() {
        return lstTienda;
    }

    public void setLstTienda(List<Tienda> lstTienda) {
        this.lstTienda = lstTienda;
    }

    public TiendaBean() {
        tienda = new Tienda();
    }

    @PostConstruct
    void init() {
        try {
            /* Se carga usuario desde la sesión */
            FacesContext fc = FacesContext.getCurrentInstance();
            ExternalContext ec = fc.getExternalContext();
            ec.getSession(true);
            ec.getFlash().setKeepMessages(true);
            this.bundle = ResourceBundle.getBundle("mensaje", fc.getViewRoot().getLocale());
            HttpSession session = (HttpSession) ec.getSession(false);
            Usuario usuario = (Usuario) session.getAttribute("amxUsr");
            if (usuario != null) {
                this.empresa = usuario.getIdEmpresa();
                cargarTiendas();
            }
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void cargarTiendas() {
        try {
            this.query = this.em.createQuery("SELECT p FROM Tienda p WHERE p.baja = false "
                    + "AND p.idEmpresa = :idEmpresa ORDER BY p.nombre", Tienda.class);
            this.query.setParameter("idEmpresa", this.empresa);
            this.lstTienda = new ArrayList<>();
            this.lstTienda = this.query.getResultList();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    /**
     * Valida si la empresa puede crear más tiendas según su Plan de Ventas.
     *
     * @return true si PUEDE crear más tiendas; false si alcanzó el límite.
     */
    public boolean validarLimiteTiendas() {
        try {
            if (this.empresa == null || this.empresa.getSuscripcion().getIdPlanVenta()== null) {
                return true; // Si no hay plan asignado, permite por defecto
            }

            Integer maxTiendas = this.empresa.getSuscripcion().getIdPlanVenta().getMaxTiendas();

            // -1 o null indica tiendas ilimitadas
            if (maxTiendas == null || maxTiendas == -1) {
                return true;
            }

            // Contar tiendas activas (baja = false) de la empresa
            Query qCount = this.em.createQuery(
                    "SELECT COUNT(t) FROM Tienda t WHERE t.baja = false AND t.idEmpresa = :idEmpresa",
                    Long.class
            );
            qCount.setParameter("idEmpresa", this.empresa);
            Long totalTiendas = (Long) qCount.getSingleResult();

            return totalTiendas < maxTiendas;
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error al validar límite de tiendas por plan", e);
            return false;
        }
    }

    public void nuevo_tienda() {
        // Validar límite de tiendas del plan de ventas antes de abrir el modal
        if (!validarLimiteTiendas()) {
            Integer max = (this.empresa != null && this.empresa.getSuscripcion().getIdPlanVenta() != null)
                    ? this.empresa.getSuscripcion().getIdPlanVenta().getMaxTiendas() : 0;

            FacesUtil.addErrorMessage(null,
                    "Ha alcanzado el límite máximo de " + max + " sucursales/tiendas permitidas en su plan actual. Por favor actualice su plan para registrar más sucursales.",
                    "");
            return;
        }

        this.tienda = new Tienda();
        this.tienda.setIdEmpresa(this.empresa);
        /* Se busca el último consecutivo de la tienda */
        Integer numeroTienda = null;
        try {
            numeroTienda = this.em.createQuery("SELECT t.numeroTienda FROM Tienda t "
                    + "WHERE t.idEmpresa = :idEmpresa ORDER BY t.numeroTienda DESC", Integer.class)
                    .setParameter("idEmpresa", this.empresa)
                    .setMaxResults(1)
                    .getSingleResult();
        } catch (Exception ee) {
        }
        if (numeroTienda == null) {
            numeroTienda = 1;
        } else {
            numeroTienda = numeroTienda + 1;
        }
        this.tienda.setNumeroTienda(numeroTienda);
        PrimeFaces current = PrimeFaces.current();
        current.executeScript("PF('poptienda').show();");
    }

    public void guardar() {
        if (this.tienda.getIdTienda() == null) {
            if (!validarLimiteTiendas()) {
                FacesUtil.addErrorMessage(null,
                        "No es posible crear la tienda. Ha alcanzado el límite permitido en su plan de suscripción.",
                        "");
                return;
            }
            crear();
        } else {
            actualizar();
        }
        cargarTiendas();
    }

    public void editar_tienda(Tienda tienda) {
        this.tienda = tienda;
        PrimeFaces current = PrimeFaces.current();
        current.executeScript("PF('poptienda').show();");
    }

    public void borrar_tienda(Tienda tienda) {
        try {
            uTx.begin();
            tienda.setBaja(Boolean.TRUE);
            this.em.merge(tienda);
            uTx.commit();
            this.bitacoraService.registrar("TIENDA_BAJA", "Tienda", com.misistemavendemas.auditoria.AuditoriaUtil.id(tienda), "baja=false", "baja=true");
            cargarTiendas();
            FacesUtil.addSuccessMessage(null, this.bundle.getString("registro_baja"), "");
        } catch (Exception ee) {
            try {
                uTx.rollback();
                LOG.log(Level.SEVERE, null, ee);
            } catch (IllegalStateException ex) {
                Logger.getLogger(TiendaBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SecurityException ex) {
                Logger.getLogger(TiendaBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SystemException ex) {
                Logger.getLogger(TiendaBean.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }

    private void crear() {
        try {
            uTx.begin();
            this.tienda.setBaja(Boolean.FALSE);
            this.em.persist(this.tienda);
            this.em.flush();
            uTx.commit();
            this.bitacoraService.registrarAlta("TIENDA_ALTA", "Tienda", com.misistemavendemas.auditoria.AuditoriaUtil.id(this.tienda), com.misistemavendemas.auditoria.AuditoriaUtil.foto(this.tienda));
            FacesUtil.addSuccessMessage(null, this.bundle.getString("registro_satisfactorio"), "");
        } catch (Exception ee) {
            try {
                uTx.rollback();
                LOG.log(Level.SEVERE, null, ee);
            } catch (IllegalStateException ex) {
                Logger.getLogger(TiendaBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SecurityException ex) {
                Logger.getLogger(TiendaBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SystemException ex) {
                Logger.getLogger(TiendaBean.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }

    private void actualizar() {
        try {
            java.util.Map<String, String> antesAud = this.bitacoraService.fotoActual(com.misistemavendemas.entities.Tienda.class, com.misistemavendemas.auditoria.AuditoriaUtil.id(this.tienda));
            uTx.begin();
            this.em.merge(this.tienda);
            uTx.commit();
            this.bitacoraService.registrarCambio("TIENDA_MODIFICADA", "Tienda", com.misistemavendemas.auditoria.AuditoriaUtil.id(this.tienda), antesAud, com.misistemavendemas.auditoria.AuditoriaUtil.foto(this.tienda));
            FacesUtil.addSuccessMessage(null, this.bundle.getString("actualizacion_satisfactoria"), "");
        } catch (Exception ee) {
            try {
                uTx.rollback();
                LOG.log(Level.SEVERE, null, ee);
            } catch (IllegalStateException ex) {
                Logger.getLogger(TiendaBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SecurityException ex) {
                Logger.getLogger(TiendaBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SystemException ex) {
                Logger.getLogger(TiendaBean.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }

    public void agregarContacto() {
        try {
            Contacto contacto = new Contacto();
            contacto.setIdTienda(this.tienda);
            this.contactoBean.setContacto(contacto);
            this.contactoBean.setMostrarChecks(false);
            this.contactoBean.cargarContactoExistente(this.tienda);
            PrimeFaces current = PrimeFaces.current();
            current.executeScript("PF('popcontacto').show();");
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }
    }

    public List<Tienda> cargarTiendass() {
        try {
            this.query = this.em.createQuery("SELECT p FROM Tienda p WHERE p.baja = false "
                    + "AND p.idEmpresa = :idEmpresa ORDER BY p.nombre", Tienda.class);
            this.query.setParameter("idEmpresa", this.empresa);
            return this.query.getResultList();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }

        return null;
    }

    public List<Tienda> cargarTiendasDiferentes(Tienda tienda) {
        try {
            this.query = this.em.createQuery("SELECT p FROM Tienda p WHERE p.baja = false "
                    + "AND p.idEmpresa = :idEmpresa "
            //        + "AND p.idTienda <> :idTienda "
                    + "ORDER BY p.nombre", Tienda.class);
            //this.query.setParameter("idTienda", tienda.getIdTienda());
            this.query.setParameter("idEmpresa", this.empresa);
            return this.query.getResultList();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }

        return null;
    }

    public void admin_cajas(Tienda tienda) {
        try {
            PrimeFaces current = PrimeFaces.current();
            this.tienda = tienda;
            this.cajaBean.listarCajas(tienda);
            current.executeScript("PF('popcaja').show();");
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

   /**
     * Valida si la empresa puede crear más cajas según la regla booleana del Plan de Ventas.
     * Si permiteMultiplesCajas es false, solo se permite 1 caja en total.
     * @return true si PUEDE crear más cajas; false si alcanzó el límite.
     */
    public boolean validarLimiteCajas() {
        try {
            if (this.empresa == null || this.empresa.getSuscripcion().getIdPlanVenta() == null) {
                return true; // Si no hay plan asignado, se permite por defecto
            }

            Boolean permiteMultiples = this.empresa.getSuscripcion().getIdPlanVenta().getPermiteMultiplesCajas();

            // Si el plan SÍ permite múltiples cajas, no hay límite de creación
            if (Boolean.TRUE.equals(permiteMultiples)) {
                return true;
            }

            // Si NO permite múltiples cajas (permiteMultiplesCajas = false),
            // contamos si ya existe al menos 1 caja activa en la empresa.
            Query qCount = this.em.createQuery(
                "SELECT COUNT(c) FROM Caja c WHERE c.baja = false AND c.idTienda.idEmpresa = :idEmpresa AND c.idTienda.baja = false", 
                Long.class
            );
            qCount.setParameter("idEmpresa", this.empresa);
            Long totalCajas = (Long) qCount.getSingleResult();

            // Solo permite crear la caja si la cuenta actual es 0
            return totalCajas < 1;
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error al validar la regla de múltiples cajas por plan", e);
            return false;
        }
    }

    public void nueva_caja() {
        // Validar regla de cajas del plan antes de llamar a CajaBean
        if (!validarLimiteCajas()) {
            FacesUtil.addErrorMessage(null, 
                "Su plan actual solo permite 1 caja de cobro. Para administrar múltiples cajas, por favor actualice su suscripción.", 
                "");
            return;
        }

        // Si la validación pasa, procede con la llamada original
        this.cajaBean.nueva_caja(this.tienda);
    }

    public void editar_impresoras(Tienda tienda) {
        try {
            PrimeFaces current = PrimeFaces.current();
            cargar_impresoras(tienda);
            this.tienda = tienda;
            this.tiendaDispositivo = new TiendaDispositivo();
            this.query = this.em.createQuery("SELECT t FROM TiendaDispositivo t WHERE t.baja = false "
                    + "AND t.idTienda = :idTienda AND t.actual = true", TiendaDispositivo.class);
            this.query.setParameter("idTienda", tienda);
            if (!this.query.getResultList().isEmpty()) {
                this.tiendaDispositivo = (TiendaDispositivo) this.query.setMaxResults(1).getSingleResult();
            } else {
                this.tiendaDispositivo.setIdTienda(tienda);
                this.tiendaDispositivo.setBaja(false);
            }
            current.executeScript("PF('popimpresoras').show();");
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void nuevas_impresoras() {
        try {
            this.tiendaDispositivo = new TiendaDispositivo();
            this.tiendaDispositivo.setIdTienda(this.tienda);
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void guardar_impresoras() {
        try {
            this.query = this.em.createQuery("SELECT t FROM TiendaDispositivo t WHERE t.baja = false "
                    + "AND t.idTienda = :idTienda ORDER BY t.idTienda.nombre", TiendaDispositivo.class);
            this.query.setParameter("idTienda", tienda);
            this.lstTiendaDispositivos = new ArrayList<>();
            this.lstTiendaDispositivos = this.query.getResultList();
            uTx.begin();
            for (TiendaDispositivo td : this.lstTiendaDispositivos) {
                td.setActual(false);
                this.em.merge(td);
            }

            this.tiendaDispositivo.setActual(true);
            if (this.tiendaDispositivo.getIdTiendaDispositivo() == null) {
                this.em.persist(this.tiendaDispositivo);
            } else {
                this.em.merge(this.tiendaDispositivo);
            }
            this.em.flush();
            uTx.commit();
            cargar_impresoras(this.tienda);
            FacesUtil.addSuccessMessage(null, this.bundle.getString("actualizacion_satisfactoria"), "");
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void cargar_impresoras(Tienda tienda) {
        try {
            this.query = this.em.createQuery("SELECT t FROM TiendaDispositivo t WHERE t.baja = false "
                    + "AND t.idTienda = :idTienda ORDER BY t.idTienda.nombre", TiendaDispositivo.class);
            this.query.setParameter("idTienda", tienda);
            this.lstTiendaDispositivos = new ArrayList<>();
            this.lstTiendaDispositivos = this.query.getResultList();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void test_printer_ticket() {
        String host = MyUtil.getVariableAmbiente("main_host");
        String port = MyUtil.getVariableAmbiente("jasper_port");
        String url = MyUtil.getVariableAmbiente("path_reporte");
        String nombreImpresora = this.tiendaDispositivo.getImpresoraTicketNombre().replace(" ", "_");
        String nombre_reporte = "&reportUnit=/reportes/test_ticket&NOMBRE_IMPRESORA=" + nombreImpresora;
        url = host + ":" + port + "/" + url + nombre_reporte;

        AmxPrintConf impr = new AmxPrintConf();
        impr.setComputerId(this.tiendaDispositivo.getComputadoraId());
        impr.setPrinterId(this.tiendaDispositivo.getImpresoraTicketId());
        impr.setFileToPrint(url);
        List<AmxPrintConf> lst = new ArrayList<>();
        lst.add(impr);
        this.impresionBean.setImpresion(lst);
        this.impresionBean.enviar_impresion();
    }

    public void test_printer_labels() {
        String host = MyUtil.getVariableAmbiente("main_host");
        String port = MyUtil.getVariableAmbiente("jasper_port");
        String url = MyUtil.getVariableAmbiente("path_reporte");
        String nombre_reporte = "&reportUnit=/reportes/etiqueta_demo&ID_TIENDA=" + this.tienda.getIdTienda();
        url = host + ":" + port + "/" + url + nombre_reporte;

        AmxPrintConf impr = new AmxPrintConf();
        impr.setComputerId(this.tiendaDispositivo.getComputadoraId());
        impr.setPrinterId(this.tiendaDispositivo.getImpresoraEtiquetaId());
        impr.setFileToPrint(url);
        List<AmxPrintConf> lst = new ArrayList<>();
        lst.add(impr);
        this.impresionBean.setImpresion(lst);
        this.impresionBean.enviar_impresion();
    }

    public void editar_terminales(Tienda tienda) {
        try {
            PrimeFaces current = PrimeFaces.current();
            this.tienda = tienda;

            // Cargar las cajas asociadas a la tienda para mostrarlas en la gestión de la terminal
            this.cajaBean.listarCajas(tienda);

            // Cargar terminales registradas para las cajas de la tienda
            cargar_terminales(tienda);

            // Inicializar nuevo objeto para la forma
            nueva_terminal();

            current.executeScript("PF('popterminales').show();");
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    /**
     * Carga el listado de terminales de pago registradas en las cajas de una
     * tienda
     */
    public void cargar_terminales(Tienda tienda) {
        try {
            this.query = this.em.createQuery(
                    "SELECT c FROM ConfiguracionTerminalPago c WHERE c.idCaja.idTienda = :idTienda AND c.baja = false "
                    + "ORDER BY c.idCaja.numeroCaja, c.nombreTerminal", ConfiguracionTerminalPago.class);
            this.query.setParameter("idTienda", tienda);
            this.lstTerminalesPago = this.query.getResultList();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
            this.lstTerminalesPago = new ArrayList<>();
        }
    }

    /**
     * Limpia el formulario para registrar una nueva terminal
     */
    public void nueva_terminal() {
        this.configuracionTerminalPago = new ConfiguracionTerminalPago();
        this.configuracionTerminalPago.setProveedor("MERCADO_PAGO");
        this.configuracionTerminalPago.setEsSandbox(true);
        this.configuracionTerminalPago.setActivo(true);
        this.configuracionTerminalPago.setBaja(false);
    }

    /**
     * Selecciona una terminal para edición
     */
    public void editar_terminal(ConfiguracionTerminalPago terminal) {
        this.configuracionTerminalPago = terminal;
    }

    /**
     * Guarda o actualiza la configuración de la terminal
     */
    public void guardar_terminal() {
        try {
            boolean dispositivoEnUso = this.em.createQuery(
                    "SELECT COUNT(t) FROM ConfiguracionTerminalPago t "
                    + "WHERE t.deviceId = :deviceId "
                    + "  AND t.activo = true "
                    + "  AND t.idCaja != :caja", Long.class)
                    .setParameter("deviceId", configuracionTerminalPago.getDeviceId())
                    .setParameter("caja", configuracionTerminalPago.getIdCaja())
                    .getSingleResult() > 0;

            if (dispositivoEnUso) {
                FacesUtil.addErrorMessage(null, "Error", "El Device ID (S/N) ya está asignado a otra caja activa. Desactívalo de la caja anterior antes de reasignarlo.");
                return;
            }
            uTx.begin();

            if (this.configuracionTerminalPago.getIdConfiguracionTerminal() == null) {
                this.configuracionTerminalPago.setFechaRegistro(new Date());
                this.em.persist(this.configuracionTerminalPago);
            } else {
                this.configuracionTerminalPago.setFechaModificacion(new Date());
                this.em.merge(this.configuracionTerminalPago);
            }

            this.em.flush();
            uTx.commit();

            cargar_terminales(this.tienda);
            nueva_terminal();

            FacesUtil.addSuccessMessage(null, this.bundle.getString("actualizacion_satisfactoria"), "");
        } catch (Exception ee) {
            try {
                uTx.rollback();
                LOG.log(Level.SEVERE, ee.getMessage());
            } catch (Exception ex) {
                LOG.log(Level.SEVERE, null, ex);
            }
        }
    }

    /**
     * Desactiva / Elimina una terminal
     */
    public void borrar_terminal(ConfiguracionTerminalPago terminal) {
        try {
            uTx.begin();
            // Si manejas eliminación física:
            //this.em.remove(this.em.merge(terminal));
            terminal.setBaja(true);
            this.em.merge(terminal);
            this.em.flush();
            uTx.commit();
            this.bitacoraService.registrar("TERMINAL_PAGO_BAJA", "ConfiguracionTerminalPago", com.misistemavendemas.auditoria.AuditoriaUtil.id(terminal), "baja=false", "baja=true");

            cargar_terminales(this.tienda);
            nueva_terminal();
            FacesUtil.addSuccessMessage(null, this.bundle.getString("registro_baja"), "");
        } catch (Exception ee) {
            try {
                uTx.rollback();
                LOG.log(Level.SEVERE, ee.getMessage());
            } catch (Exception ex) {
                LOG.log(Level.SEVERE, null, ex);
            }
        }
    }

    /**
     * Consulta el estado actual de la terminal seleccionada directamente en
     * Mercado Pago
     */
    public void consultarModoTerminal(ConfiguracionTerminalPago terminal) {
        if ("MERCADO_PAGO".equals(terminal.getProveedor())) {
            String modo = mpPointService.obtenerModoOperacionTerminal(terminal);
            if (modo != null) {
                terminal.setOperatingMode(modo);
                FacesUtil.addSuccessMessage(null, "Modo de la terminal obtenido: " + modo, "");
            } else {
                FacesUtil.addErrorMessage(null, "No se pudo obtener el estado de la terminal en Mercado Pago.", "");
            }
        }
    }

    /**
     * Cambia el modo de la terminal (PDV / STANDALONE) vía API PATCH
     */
    public void cambiarModoTerminal(ConfiguracionTerminalPago terminal, String nuevoModo) {
        if ("MERCADO_PAGO".equals(terminal.getProveedor())) {
            boolean exito = mpPointService.cambiarModoOperacionTerminal(terminal, nuevoModo);
            if (exito) {
                terminal.setOperatingMode(nuevoModo);
                FacesUtil.addSuccessMessage(null, "Modo de operación actualizado a " + nuevoModo + " con éxito. Reinicie la terminal para que los cambios surtan efecto", "");
            } else {
                FacesUtil.addErrorMessage(null, "Error al actualizar el modo de la terminal en Mercado Pago.", "");
            }
        }
    }

    public void consultarTodosLosModosAutomático() {
        if (this.lstTerminalesPago != null) {
            for (ConfiguracionTerminalPago term : this.lstTerminalesPago) {
                if ("MERCADO_PAGO".equals(term.getProveedor())) {
                    String modo = mpPointService.obtenerModoOperacionTerminal(term);
                    if (modo != null) {
                        mapaModoTerminal.put(term.getIdConfiguracionTerminal(), modo);
                    }
                }
            }
        }
    }

    public void obtenerDatosMercadoPago() {
        String token = this.configuracionTerminalPago.getAccessToken();
        if (token == null || token.trim().isEmpty()) {
            FacesUtil.addErrorMessage(null, "Debe ingresar el Access Token para consultar Mercado Pago.", "");
            return;
        }

        // 1. Obtener User ID
        String userId = mpPointService.obtenerUserId(token);
        if (userId == null) {
            FacesUtil.addErrorMessage(null, "No se pudo validar el Access Token.", "");
            return;
        }

        // 2. Obtener Store ID (puedes pasar un external_id o buscar las tiendas de la cuenta)
        String storeId = mpPointService.obtenerStoreId(token, userId, null);
        if (storeId != null) {
            this.configuracionTerminalPago.setStoreId(storeId);
            FacesUtil.addSuccessMessage(null, "Store ID obtenido: " + storeId, "");
        } else {
            FacesUtil.addErrorMessage(null, "No se encontró ninguna tienda asociada a este usuario.", "");
        }

        // 3. Obtener terminales registradas en MP (Opcional: Si el usuario tiene terminales en la API)
        List<JSONObject> dispositivos = mpPointService.obtenerDispositivosPoint(token, storeId);
        if (!dispositivos.isEmpty()) {
            // Tomamos por defecto el primero si el deviceId está vacío
            JSONObject primerDispositivo = dispositivos.get(0);
            //if (this.configuracionTerminalPago.getDeviceId() == null || this.configuracionTerminalPago.getDeviceId().isEmpty()) {
            this.configuracionTerminalPago.setDeviceId(primerDispositivo.getString("id"));
            //}
            FacesUtil.addSuccessMessage(null, "Se encontraron " + dispositivos.size() + " terminales en Mercado Pago.", "");
        }
    }
}
