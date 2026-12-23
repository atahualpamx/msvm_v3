package com.misistemavendemas.bean;

import com.misistemavendemas.datamodel.ProductoColorTipoMaterialLazyDataModel;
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
import com.misistemavendemas.util.FacesUtil;
import java.util.ResourceBundle;
import jakarta.faces.context.ExternalContext;
import jakarta.faces.context.FacesContext;
import jakarta.servlet.http.HttpSession;
import com.misistemavendemas.entities.Empresa;
import com.misistemavendemas.entities.Almacen;
import com.misistemavendemas.entities.AlmacenProducto;
import com.misistemavendemas.entities.Empleado;
import com.misistemavendemas.entities.Inventario;
import com.misistemavendemas.entities.InventarioAlmacenProducto;
import com.misistemavendemas.entities.Tienda;
import com.misistemavendemas.entities.Usuario;
import java.io.File;
import java.nio.file.Files;
import java.util.Calendar;
import java.util.Date;
import java.util.stream.Stream;
import jakarta.annotation.Resource;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.HeuristicMixedException;
import jakarta.transaction.HeuristicRollbackException;
import jakarta.transaction.NotSupportedException;
import jakarta.transaction.RollbackException;
import jakarta.transaction.SystemException;
import jakarta.transaction.UserTransaction;
import com.misistemavendemas.entities.AjusteAlmacen;
import com.misistemavendemas.entities.EmpresaSuscripcion;
import com.misistemavendemas.entities.ProductoColorTipoMaterial;
import com.misistemavendemas.entities.Talla;
import com.misistemavendemas.services.InventarioService;
import com.misistemavendemas.util.TxUtil;
import com.misistemavendemas.task.TaskInventarioAlmacen;
import com.misistemavendemas.util.MyUtil;
import com.misistemavendemas.views.VCardexEntradaProducto;
import com.misistemavendemas.views.VCardexSalidaProducto;
import java.io.FileInputStream;
import java.io.InputStream;
import java.math.BigDecimal;
import java.net.URL;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import jakarta.inject.Inject;
import jakarta.persistence.TypedQuery;
import org.primefaces.PrimeFaces;
import org.primefaces.component.datatable.DataTable;
import org.primefaces.event.CellEditEvent;
import org.primefaces.event.FileUploadEvent;
import org.primefaces.event.ToggleEvent;
import org.primefaces.model.DefaultStreamedContent;
import org.primefaces.model.LazyDataModel;
import org.primefaces.model.StreamedContent;
import org.primefaces.model.Visibility;
import org.primefaces.model.file.UploadedFile;

/**
 *
 * @author AtahualpaMx
 */
@ViewScoped
@Named("almacenBean")
public class AlmacenBean implements Serializable {

    @PersistenceContext(unitName = "amx-corePU")
    private EntityManager em;
    @Resource
    private UserTransaction uTx;
    @Inject
    private InventarioService inventarioService;
    @Inject
    private ConfiguracionBean configuracionBean;
    @Inject
    private TallaBean tallaBean;
    private ResourceBundle bundleMessage;
    private ResourceBundle bundleLabel;
    private static final Logger LOG = Logger.getLogger(AlmacenBean.class.getCanonicalName());
    private Query query = null;
    private Empresa empresa;
    private Almacen almacen;
    private Usuario usuario;
    private Inventario inventario;
    private AlmacenProducto almacenProductoSeleccionado;
    private Tienda tienda;
    private String codigoBarras;
    private String tmpFile;
    private String cardex_producto;
    private boolean permitirActualizar;
    private AjusteAlmacen ajusteAlmacen;
    private AlmacenProducto almacenProducto;
    private UploadedFile archivoInventario;
    private StreamedContent reporteExcel;
    private EmpresaSuscripcion suscripcion;
    private Object valorSeleccionado;
    private List<Almacen> lstAlmacen;
    private List<Tienda> lstTienda;
    private List<Empleado> lstEmpleado;
    private List<AlmacenProducto> lstAlmacenProducto;
    private List<AlmacenProducto> lstAlmacenProductoSeleccionado;
    private List<ProductoColorTipoMaterial> lstPctm;
    private List<InventarioAlmacenProducto> lstInventarioAlmacen;
    private List<String> lstUltimosCodigos;
    private List<String> lstCodigosInexistentes;
    private List<VCardexEntradaProducto> lstCardexEntradaProducto;
    private List<VCardexSalidaProducto> lstCardexSalidaProducto;
    private List<String> lstEncabezados;
    private List<Map<String, Object>> lstTmp;
    private LazyDataModel<ProductoColorTipoMaterial> lazyPctm;
    private List<Talla> lstTallas;

    public List<Talla> getLstTallas() {
        return lstTallas;
    }

    public void setLstTallas(List<Talla> lstTallas) {
        this.lstTallas = lstTallas;
    }

    public AlmacenProducto getAlmacenProducto() {
        return almacenProducto;
    }

    public void setAlmacenProducto(AlmacenProducto almacenProducto) {
        this.almacenProducto = almacenProducto;
    }

    public LazyDataModel<ProductoColorTipoMaterial> getLazyPctm() {
        return lazyPctm;
    }

    public void setLazyPctm(LazyDataModel<ProductoColorTipoMaterial> lazyPctm) {
        this.lazyPctm = lazyPctm;
    }

    public Object getValorSeleccionado() {
        return valorSeleccionado;
    }

    public void setValorSeleccionado(Object valorSeleccionado) {
        this.valorSeleccionado = valorSeleccionado;
    }

    public List<Map<String, Object>> getLstTmp() {
        return lstTmp;
    }

    public void setLstTmp(List<Map<String, Object>> lstTmp) {
        this.lstTmp = lstTmp;
    }

    public List<String> getLstEncabezados() {
        return lstEncabezados;
    }

    public void setLstEncabezados(List<String> lstEncabezados) {
        this.lstEncabezados = lstEncabezados;
    }

    public List<ProductoColorTipoMaterial> getLstPctm() {
        return lstPctm;
    }

    public void setLstPctm(List<ProductoColorTipoMaterial> lstPctm) {
        this.lstPctm = lstPctm;
    }

    public String getCardex_producto() {
        return cardex_producto;
    }

    public void setCardex_producto(String cardex_producto) {
        this.cardex_producto = cardex_producto;
    }

    public List<VCardexSalidaProducto> getLstCardexSalidaProducto() {
        return lstCardexSalidaProducto;
    }

    public void setLstCardexSalidaProducto(List<VCardexSalidaProducto> lstCardexSalidaProducto) {
        this.lstCardexSalidaProducto = lstCardexSalidaProducto;
    }

    public List<VCardexEntradaProducto> getLstCardexEntradaProducto() {
        return lstCardexEntradaProducto;
    }

    public void setLstCardexEntradaProducto(List<VCardexEntradaProducto> lstCardexEntradaProducto) {
        this.lstCardexEntradaProducto = lstCardexEntradaProducto;
    }

    public StreamedContent getReporteExcel() {
        return reporteExcel;
    }

    public void setReporteExcel(StreamedContent reporteExcel) {
        this.reporteExcel = reporteExcel;
    }

    public Tienda getTienda() {
        return tienda;
    }

    public void setTienda(Tienda tienda) {
        this.tienda = tienda;
    }

    public AlmacenProducto getAlmacenProductoSeleccionado() {
        return almacenProductoSeleccionado;
    }

    public void setAlmacenProductoSeleccionado(AlmacenProducto almacenProductoSeleccionado) {
        this.almacenProductoSeleccionado = almacenProductoSeleccionado;
    }

    public List<String> getLstCodigosInexistentes() {
        return lstCodigosInexistentes;
    }

    public void setLstCodigosInexistentes(List<String> lstCodigosInexistentes) {
        this.lstCodigosInexistentes = lstCodigosInexistentes;
    }

    public List<String> getLstUltimosCodigos() {
        return lstUltimosCodigos;
    }

    public void setLstUltimosCodigos(List<String> lstUltimosCodigos) {
        this.lstUltimosCodigos = lstUltimosCodigos;
    }

    public List<AlmacenProducto> getLstAlmacenProductoSeleccionado() {
        return lstAlmacenProductoSeleccionado;
    }

    public void setLstAlmacenProductoSeleccionado(List<AlmacenProducto> lstAlmacenProductoSeleccionado) {
        this.lstAlmacenProductoSeleccionado = lstAlmacenProductoSeleccionado;
    }

    public boolean isPermitirActualizar() {
        return permitirActualizar;
    }

    public void setPermitirActualizar(boolean permitirActualizar) {
        this.permitirActualizar = permitirActualizar;
    }

    public UploadedFile getArchivoInventario() {
        return archivoInventario;
    }

    public void setArchivoInventario(UploadedFile archivoInventario) {
        this.archivoInventario = archivoInventario;
    }

    public Inventario getInventario() {
        return inventario;
    }

    public void setInventario(Inventario inventario) {
        this.inventario = inventario;
    }

    public List<InventarioAlmacenProducto> getLstInventarioAlmacen() {
        return lstInventarioAlmacen;
    }

    public void setLstInventarioAlmacen(List<InventarioAlmacenProducto> lstInventarioAlmacen) {
        this.lstInventarioAlmacen = lstInventarioAlmacen;
    }

    public String getCodigoBarras() {
        return codigoBarras;
    }

    public void setCodigoBarras(String codigoBarras) {
        this.codigoBarras = codigoBarras;
    }

    public List<AlmacenProducto> getLstAlmacenProducto() {
        return lstAlmacenProducto;
    }

    public void setLstAlmacenProducto(List<AlmacenProducto> lstAlmacenProducto) {
        this.lstAlmacenProducto = lstAlmacenProducto;
    }

    public List<Tienda> getLstTienda() {
        return lstTienda;
    }

    public void setLstTienda(List<Tienda> lstTienda) {
        this.lstTienda = lstTienda;
    }

    public List<Empleado> getLstEmpleado() {
        return lstEmpleado;
    }

    public void setLstEmpleado(List<Empleado> lstEmpleado) {
        this.lstEmpleado = lstEmpleado;
    }

    public AjusteAlmacen getAjusteAlmacen() {
        return ajusteAlmacen;
    }

    public void setAjusteAlmacen(AjusteAlmacen ajusteAlmacen) {
        this.ajusteAlmacen = ajusteAlmacen;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public void setUsuario(Usuario usuario) {
        this.usuario = usuario;
    }

    public Empresa getEmpresa() {
        return empresa;
    }

    public void setEmpresa(Empresa empresa) {
        this.empresa = empresa;
    }

    public Almacen getAlmacen() {
        return almacen;
    }

    public void setAlmacen(Almacen almacen) {
        this.almacen = almacen;
    }

    public List<Almacen> getLstAlmacen() {
        return lstAlmacen;
    }

    public void setLstAlmacen(List<Almacen> lstAlmacen) {
        this.lstAlmacen = lstAlmacen;
    }

    public AlmacenBean() {
        almacen = new Almacen();
    }

    @PostConstruct
    void init() {
        try {
            /* Se carga usuario desde la sesión */
            FacesContext fc = FacesContext.getCurrentInstance();
            ExternalContext ec = fc.getExternalContext();
            this.bundleMessage = ResourceBundle.getBundle("mensaje", fc.getViewRoot().getLocale());
            this.bundleLabel = ResourceBundle.getBundle("etiqueta", fc.getViewRoot().getLocale());
            ec.getSession(true);
            ec.getFlash().setKeepMessages(true);
            HttpSession session = (HttpSession) ec.getSession(false);
            Usuario usuario = (Usuario) session.getAttribute("amxUsr");
            if (usuario != null) {
                this.usuario = usuario;
                this.empresa = usuario.getIdEmpresa();
                this.query = this.em.createQuery("SELECT t.idTienda FROM EmpleadoTienda t "
                        + "WHERE t.idEmpleado = :idEmpleado AND t.baja = false", Tienda.class);
                this.query.setParameter("idEmpleado", this.usuario.getIdEmpleado());
                this.tienda = (Tienda) this.query.setMaxResults(1).getSingleResult();

                cargarAlmacenes();
            }
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    private void cargarCatalogos() {
        try {
            //Se cargan las tiendas pertenecientes a la empresa
            this.query = this.em.createQuery("SELECT t FROM Tienda t WHERE t.baja = false "
                    + "AND t.idEmpresa = :idEmpresa ORDER BY t.nombre", Tienda.class);
            this.query.setParameter("idEmpresa", this.empresa);
            lstTienda = new ArrayList<Tienda>();
            this.lstTienda = this.query.getResultList();
        } catch (Exception ee) {
        }
    }

    public void cambioTienda() {
        try {
            //Se cargan las tiendas pertenecientes a la empresa
            this.query = this.em.createQuery("SELECT t.idEmpleado FROM EmpleadoTienda t WHERE t.baja = false AND t.idTienda = :idTienda "
                    + "ORDER BY t.idEmpleado.idPersona.primerApellido, t.idEmpleado.idPersona.segundoApellido, "
                    + "t.idEmpleado.idPersona.nombre", Empleado.class);
            this.query.setParameter("idTienda", this.almacen.getIdTienda());
            lstEmpleado = new ArrayList<Empleado>();
            this.lstEmpleado = this.query.getResultList();
        } catch (Exception ee) {
        }
    }

    public void cargarAlmacenes() {
        try {
            borrar_archivo_temporal();
            this.query = this.em.createQuery("SELECT p FROM Almacen p WHERE p.baja = false AND p.idTienda.idEmpresa = :idEmpresa ORDER BY p.nombre", Almacen.class);
            this.query.setParameter("idEmpresa", this.empresa);
            this.lstAlmacen = new ArrayList<>();
            this.lstAlmacen = this.query.getResultList();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public List<Almacen> cargarAlmaceness() {
        List<Almacen> lstMiAlmacen = new ArrayList<>();
        try {
            this.query = this.em.createQuery("SELECT p FROM Almacen p WHERE p.baja = false "
                    + "AND p.idTienda.idEmpresa = :idEmpresa ORDER BY p.nombre", Almacen.class);
            this.query.setParameter("idEmpresa", this.empresa);
            lstMiAlmacen = this.query.getResultList();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
        return lstMiAlmacen;
    }

    public List<Almacen> cargarAlmaceness(Tienda tienda) {
        List<Almacen> lstMiAlmacen = new ArrayList<>();
        try {
            this.query = this.em.createQuery("SELECT p FROM Almacen p "
                    + "WHERE p.baja = false AND p.idTienda = :idTienda "
                    + "ORDER BY p.nombre", Almacen.class);
            this.query.setParameter("idTienda", tienda);
            lstMiAlmacen = this.query.getResultList();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
        return lstMiAlmacen;
    }

    /**
     * Valida si la empresa ha alcanzado el límite de almacenes permitidos en su
     * Plan de Ventas (navegando mediante la relación Almacen -> Tienda ->
     * Empresa).
     *
     * @return true si PUEDE crear más almacenes; false si alcanzó el límite.
     */
    public boolean validarLimiteAlmacenes() {
        try {
            if (this.empresa == null || this.empresa.getSuscripcion().getIdPlanVenta() == null) {
                return true;
            }

            Integer maxAlmacenes = this.empresa.getSuscripcion().getIdPlanVenta().getMaxAlmacenes();

            // -1 o null representa almacenes ilimitados
            if (maxAlmacenes == null || maxAlmacenes == -1) {
                return true;
            }

            // Contar almacenes activos pertenecientes a las tiendas de la empresa
            Query qCount = this.em.createQuery(
                    "SELECT COUNT(a) FROM Almacen a WHERE a.baja = false AND a.idTienda.idEmpresa = :idEmpresa AND a.idTienda.baja = false",
                    Long.class
            );
            qCount.setParameter("idEmpresa", this.empresa);
            Long totalAlmacenes = (Long) qCount.getSingleResult();

            return totalAlmacenes < maxAlmacenes;
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error al validar límite de almacenes por plan", e);
            return false;
        }
    }

    public void nuevo_almacen() {
        // Validar límite de almacenes permitidos en el plan de la empresa
        if (!validarLimiteAlmacenes()) {
            Integer max = (this.empresa != null && this.empresa.getSuscripcion().getIdPlanVenta() != null)
                    ? this.empresa.getSuscripcion().getIdPlanVenta().getMaxAlmacenes(): 0;

            FacesUtil.addErrorMessage(null,
                    "Ha alcanzado el límite máximo de " + max + " almacenes permitidos en su plan actual. Por favor actualice su plan para registrar más almacenes.",
                    "");
            return;
        }

        this.almacen = new Almacen();
        cargarCatalogos();
        PrimeFaces current = PrimeFaces.current();
        current.executeScript("PF('popalmacen').show();");
    }

    public void guardar() {
        if (this.almacen.getIdAlmacen() == null) {
            if (!validarLimiteAlmacenes()) {
                FacesUtil.addErrorMessage(null,
                        "No es posible crear el almacén. Ha alcanzado el límite permitido en su plan de suscripción.",
                        "");
                return;
            }
            crear();
        } else {
            actualizar();
        }

        PrimeFaces.current().executeScript("PF('popalmacen').hide();");
    }

    public void editar_almacen(Almacen almacen) {
        this.almacen = almacen;
        cargarCatalogos();
        cambioTienda();
        PrimeFaces current = PrimeFaces.current();
        current.executeScript("PF('popalmacen').show();");
    }

    public void borrar_almacen(Almacen almacen) {
        try {
            if (is_en_uso(almacen)) {
                FacesUtil.addWarningMessage(null, bundleMessage.getString("alm_warn_baja"), "");
            } else {
                uTx.begin();
                almacen.setBaja(Boolean.TRUE);
                this.em.merge(almacen);
                uTx.commit();
                cargarAlmacenes();
                FacesUtil.addSuccessMessage(null, bundleMessage.getString("registro_baja"), "");
            }
        } catch (Exception ee) {
            try {
                uTx.rollback();
            } catch (IllegalStateException ex) {
                Logger.getLogger(AlmacenBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SecurityException ex) {
                Logger.getLogger(AlmacenBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SystemException ex) {
                Logger.getLogger(AlmacenBean.class.getName()).log(Level.SEVERE, null, ex);
            }
            LOG.log(Level.SEVERE, null, ee);
        }
    }

    private void crear() {
        try {
            uTx.begin();
            this.almacen.setBaja(Boolean.FALSE);
            this.em.persist(this.almacen);
            this.em.flush();

            uTx.commit();
            FacesUtil.addSuccessMessage(null, bundleMessage.getString("registro_satisfactorio"), "");
        } catch (Exception ee) {
            try {
                uTx.rollback();
            } catch (IllegalStateException ex) {
                Logger.getLogger(AlmacenBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SecurityException ex) {
                Logger.getLogger(AlmacenBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SystemException ex) {
                Logger.getLogger(AlmacenBean.class.getName()).log(Level.SEVERE, null, ex);
            }
            LOG.log(Level.SEVERE, null, ee);
        }
    }

    private void actualizar() {
        try {
            uTx.begin();
            this.em.merge(this.almacen);
            uTx.commit();
            FacesUtil.addSuccessMessage(null, bundleMessage.getString("actualizacion_satisfactoria"), "");
        } catch (Exception ee) {
            try {
                uTx.rollback();
            } catch (IllegalStateException ex) {
                Logger.getLogger(AlmacenBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SecurityException ex) {
                Logger.getLogger(AlmacenBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SystemException ex) {
                Logger.getLogger(AlmacenBean.class.getName()).log(Level.SEVERE, null, ex);
            }
            LOG.log(Level.SEVERE, null, ee);
        }
    }

    private Boolean is_en_uso(Almacen almacen) {
        try {
            this.query = this.em.createQuery("SELECT e FROM AlmacenProducto e "
                    + "WHERE e.baja = false AND e.idAlmacen = :idAlmacen "
                    + "AND e.idAlmacen.baja = false AND e.idAlmacen.idTienda.baja = false", AlmacenProducto.class);
            this.query.setParameter("idAlmacen", almacen);
            return (this.query.getResultList().size() > 0);
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }

        return false;
    }

//    public void ver_almacen(Almacen almacen) {
//        try {
//            PrimeFaces current = PrimeFaces.current();
//            this.lstAlmacenProducto = new ArrayList<>();
//            this.lstPctm = new ArrayList<>();
//            cargar_almacen_producto(almacen);
//            //generar_reporte_excel(almacen);
//            current.executeScript("PF('popproducto').show();");
//        } catch (Exception ee) {
//            LOG.log(Level.SEVERE, null, ee);
//        }
//    }
    public void ver_almacen(Almacen almacen) {
        try {
            this.almacen = almacen; // Guarda el almacén seleccionado

            // Carga el LazyDataModel con el almacén
            cargarLazyProductosAlmacen();

            PrimeFaces current = PrimeFaces.current();
            current.executeScript("PF('popproducto').show();");
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, "Error al ver almacén: {0}", ee.getMessage());
        }
    }

    public void cargarLazyProductosAlmacen() {
        // Solo inicializa el LazyDataModel si tenemos un almacén seleccionado y el EM
        if (em != null && almacen != null) {
            this.lazyPctm = new ProductoColorTipoMaterialLazyDataModel(em, this.almacen);
        } else {
            LOG.log(Level.SEVERE, "Error al ver almacén: {0}",
                    "No se puede inicializar ProductoColorTipoMaterialLazyDataModel: Almacén o EM es nulo.");
        }
    }

    public void onAlmacenChange() {
        cargarLazyProductosAlmacen();
    }

    public void cargar_almacen_producto(Almacen almacen) {
        try {
            this.almacen = almacen;

            this.query = this.em.createQuery("SELECT DISTINCT p.idProductoColorTipoMaterial "
                    + "FROM AlmacenProducto p "
                    + "WHERE p.baja = false AND p.idAlmacen = :idAlmacen "
                    + "ORDER BY p.idProductoColorTipoMaterial.idProducto.idMarca.nombre, p.idProductoColorTipoMaterial.idProducto.clave, "
                    + "p.idProductoColorTipoMaterial.idTipoMaterial.nombre, p.idProductoColorTipoMaterial.idColor.nombre",
                    ProductoColorTipoMaterial.class);
            this.query.setParameter("idAlmacen", almacen);
            this.lstPctm = this.query.setFirstResult(0).getResultList();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }
    }

    public List<AlmacenProducto> mostrar_inventario(ProductoColorTipoMaterial pctm) {
        return this.lstAlmacenProducto;
    }

    public void onRowToggle(ToggleEvent event) {
        if (event.getVisibility() == Visibility.VISIBLE) {
            ProductoColorTipoMaterial pctm = (ProductoColorTipoMaterial) event.getData();
            cargarDetalleProducto(pctm);
        }
    }

    public void cargarDetalleProducto(ProductoColorTipoMaterial pctm) {
        this.lstAlmacenProducto = new ArrayList<>();
        List<Object[]> lstEncabezadosTmp = new ArrayList<>();
        this.lstEncabezados = new ArrayList<>();
        this.lstTmp = new ArrayList<>();

        try {
            // 1. Obtener los encabezados de tallas
            Query qq = this.em.createQuery("SELECT DISTINCT p.idTalla.mex, p.idAlmacenProducto "
                    + "FROM AlmacenProducto p "
                    + "WHERE p.baja = false AND p.idAlmacen = :idAlmacen "
                    + "AND p.idProductoColorTipoMaterial = :idPctm "
                    + "ORDER BY p.idTalla.mex", Object[].class)
                    .setParameter("idAlmacen", this.almacen)
                    .setParameter("idPctm", pctm);
            lstEncabezadosTmp = qq.getResultList();

            if (lstEncabezadosTmp.isEmpty()) {
                return;
            }

            // La talla se envía como parámetro (no se concatena) y el alias es fijo (c0, c1, ...)
            // para evitar inyección SQL de segundo orden con valores del catálogo.
            StringBuilder caseClause = new StringBuilder();
            List<String> tallasParam = new ArrayList<>();
            for (Object[] talla : lstEncabezadosTmp) {
                // Guardamos la clave completa en lstEncabezados
                this.lstEncabezados.add(talla[0].toString() + "_" + talla[1].toString());
                caseClause.append("MAX(CASE WHEN t.mex = ? THEN ap.existencia ELSE 0 END) AS c")
                        .append(tallasParam.size()).append(", ");
                tallasParam.add(talla[0].toString());
            }

            if (caseClause.length() > 0) {
                caseClause.setLength(caseClause.length() - 2);
            }

            // 2. Consulta dinámica
            String queryStr = String.format(
                    "SELECT %s FROM AlmacenProducto ap "
                    + "INNER JOIN Talla t ON ap.idTalla = t.idTalla "
                    + "WHERE ap.idProductoColorTipoMaterial = ? AND ap.idAlmacen = ? "
                    + "GROUP BY ap.idProductoColorTipoMaterial", caseClause.toString());

            Query q = em.createNativeQuery(queryStr);
            int posParam = 1;
            for (String tallaMex : tallasParam) {
                q.setParameter(posParam++, tallaMex);
            }
            q.setParameter(posParam++, pctm.getIdProductoColorTipoMaterial());
            q.setParameter(posParam, this.almacen.getIdAlmacen());

            List<?> resultados = q.getResultList();

            // 3. Procesamiento de resultados
            for (Object item : resultados) {
                Object[] row = (item instanceof Object[]) ? (Object[]) item : new Object[]{item};
                Map<String, Object> fila = new HashMap<>();
                double suma = 0.0;

                for (int i = 0; i < row.length; i++) {
                    // Usar la misma clave guardada en lstEncabezados
                    String campoHeader = this.lstEncabezados.get(i);
                    Object valor = row[i];

                    double cantidad = convertirANumero(valor);
                    fila.put(campoHeader, cantidad);
                    suma += cantidad;
                }

                fila.put("Total", suma);
                this.lstTmp.add(fila);
            }

            // 4. Agregar "Total" a los encabezados
            if (!this.lstEncabezados.contains("Total")) {
                this.lstEncabezados.add("Total");
            }

        } catch (Exception ee) {
            LOG.log(Level.SEVERE, "Error al cargar detalle del producto", ee);
        }
    }

// Método auxiliar seguro para convertir cualquier valor dinámico a double
    private double convertirANumero(Object valor) {
        if (valor == null) {
            return 0.0;
        }
        if (valor instanceof Number) {
            return ((Number) valor).doubleValue();
        }
        try {
            return Double.parseDouble(valor.toString().trim());
        } catch (NumberFormatException e) {
            return 0.0;
        }
    }

    public void onCellEditAlmacenProducto(CellEditEvent event) {
        Object oldValue = event.getOldValue();
        Object newValue = event.getNewValue();
        AlmacenProducto select = (AlmacenProducto) event.getRowData();
        if (newValue != null && !newValue.equals(oldValue)) {
            try {
                uTx.begin();
                this.em.merge(select);
                this.em.flush();
                uTx.commit();
                FacesUtil.addSuccessMessage(null, this.bundleMessage.getString("actualizacion_satisfactoria"), "");
            } catch (Exception ex) {
                try {
                    uTx.rollback();
                } catch (SecurityException ex1) {
                    Logger.getLogger(EntradaBean.class.getName()).log(Level.SEVERE, null, ex1);
                } catch (Exception ex1) {
                    Logger.getLogger(EntradaBean.class.getName()).log(Level.SEVERE, null, ex1);
                }
            }
        }
    }

    public Long contarProductos(Almacen almacen) {
        Long total = 0L;
        try {
            this.query = this.em.createQuery("SELECT SUM(p.existencia) FROM AlmacenProducto p "
                    + "WHERE p.baja = false AND p.idAlmacen = :idAlmacen");
            this.query.setParameter("idAlmacen", almacen);

            Object res = this.query.getSingleResult();
            if (res instanceof Number) {
                total = ((Number) res).longValue();
            }
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, "Error al contar productos por almacén: " + ee.getMessage(), ee);
        }

        return total == null ? 0L : total;
    }

    public void quitar_producto_almacen(AlmacenProducto almacenProducto) {
        try {
            uTx.begin();
            almacenProducto.setBaja(true);
            this.em.merge(almacenProducto);
            this.em.flush();
            uTx.commit();
            FacesUtil.addSuccessMessage(null, this.bundleMessage.getString("actualizacion_satisfactoria"), "");
            cargar_almacen_producto(almacenProducto.getIdAlmacen());
        } catch (IllegalStateException | SecurityException | HeuristicMixedException | HeuristicRollbackException
                | NotSupportedException | RollbackException | SystemException ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void crear_ajuste(AlmacenProducto almacenProducto) {
        try {
            this.ajusteAlmacen = new AjusteAlmacen();
            this.ajusteAlmacen.setIdUsuario(this.usuario);
            this.ajusteAlmacen.setIdAlmacenProducto(almacenProducto);
            this.ajusteAlmacen.setCantidadAnterior(almacenProducto.getExistencia());
            PrimeFaces current = PrimeFaces.current();
            current.executeScript("PF('popajuste').show();");
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }
    }

    public void regenerar_codigo(AlmacenProducto almacenProducto) {
        try {
            String codigo_barras = "";
            codigo_barras = MyUtil.generarCodigoBarras(almacenProducto, em);
            uTx.begin();
            almacenProducto.setCodigoBarras(codigo_barras);
            this.em.merge(almacenProducto);
            this.em.flush();
            uTx.commit();
            FacesUtil.addSuccessMessage(null, this.bundleMessage.getString("actualizacion_satisfactoria"), "");
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage(), ee);
            FacesUtil.addErrorMessage(null, "", ee.getMessage());
        }
    }

    public void guardar_ajuste() {
        try {
            if (this.ajusteAlmacen == null || this.ajusteAlmacen.getIdAlmacenProducto() == null) {
                return;
            }

            AlmacenProducto ap = this.ajusteAlmacen.getIdAlmacenProducto();
            BigDecimal nuevaCantidad = new BigDecimal(this.ajusteAlmacen.getCantidadNueva().toString());

            // Validar que la nueva existencia no supere el tope máximo si este fue configurado
            if (ap.getCantidadMaxima() != null && ap.getCantidadMaxima().compareTo(BigDecimal.ZERO) > 0) {
                if (nuevaCantidad.compareTo(ap.getCantidadMaxima()) > 0) {
                    FacesUtil.addErrorMessage(null,
                            "No es posible guardar: La cantidad (" + nuevaCantidad + ") supera la cantidad máxima permitida (" + ap.getCantidadMaxima() + ") para este almacén.", "");
                    return; // Cancela el guardado
                }
            }

            // La cantidad anterior se lee de la base con bloqueo (no la que se veía al abrir el diálogo),
            // así un ajuste no pisa ventas hechas mientras se capturaba.
            uTx.begin();
            this.inventarioService.ajustarA(ap.getIdAlmacenProducto(), nuevaCantidad,
                    this.ajusteAlmacen.getMotivoAjuste(), this.usuario,
                    MyUtil.convertirToDate(configuracionBean.getConfigurationDateTime()));
            uTx.commit();

            cargar_almacen_producto(this.ajusteAlmacen.getIdAlmacenProducto().getIdAlmacen());
            FacesUtil.addSuccessMessage(null, this.bundleMessage.getString("actualizacion_satisfactoria"), "");
            PrimeFaces.current().executeScript("PF('popajuste').hide();");

        } catch (Exception e) {
            TxUtil.rollback(uTx);
            LOG.log(Level.SEVERE, "Error al guardar el ajuste de almacén", e);
            FacesUtil.addErrorMessage(null, "Ocurrió un error al guardar el ajuste.", "");
        }
    }

    public void realizar_inventario(Almacen almacen) {
        try {
            this.almacen = almacen;
            int consecutivo = 0;
            Date fecha = MyUtil.convertirToDate(configuracionBean.getConfigurationDateTime());
            fecha = MyUtil.convertirToDate(configuracionBean.getConfigurationDateTime());
            Calendar calendar = Calendar.getInstance();
            calendar.setTime(fecha);
            int anio = calendar.get(Calendar.YEAR);
            this.query = this.em.createQuery("SELECT i FROM Inventario i WHERE i.idAlmacen = :idalmacen "
                    + "AND i.anio = :anio ORDER BY i.idInventario DESC", Inventario.class);
            this.query.setParameter("idalmacen", almacen);
            this.query.setParameter("anio", anio);
            if (this.query.getResultList().isEmpty()) {
                consecutivo = 1;
            } else {
                consecutivo = (((Inventario) this.query.setMaxResults(1).getSingleResult()).getConsecutivo() + 1);
            }

            this.permitirActualizar = false;

            this.inventario = new Inventario();
            this.inventario.setAnio(anio);
            this.inventario.setIdAlmacen(almacen);
            this.inventario.setIdUsuario(this.usuario);
            this.inventario.setFechaInventario(MyUtil.convertirToDate(configuracionBean.getConfigurationDateTime()));
            this.inventario.setConsecutivo(consecutivo);

            uTx.begin();
            this.em.persist(this.inventario);
            this.em.flush();
            uTx.commit();
            this.lstInventarioAlmacen = new ArrayList<>();
            this.lstUltimosCodigos = new ArrayList<>();
            this.lstCodigosInexistentes = new ArrayList<>();
            PrimeFaces.current().executeScript("PF('popinventario').show();");
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void cargar_ultimo_inventario(Almacen almacen) {
        try {
            this.almacen = almacen;
            Date fecha = MyUtil.convertirToDate(configuracionBean.getConfigurationDateTime());
            fecha = MyUtil.convertirToDate(configuracionBean.getConfigurationDateTime());
            Calendar calendar = Calendar.getInstance();
            calendar.setTime(fecha);
            this.query = this.em.createQuery("SELECT i FROM Inventario i WHERE i.idAlmacen = :idAlmacen "
                    + "ORDER BY i.idInventario DESC", Inventario.class);
            this.query.setParameter("idAlmacen", almacen);
            if (!this.query.getResultList().isEmpty()) {
                this.inventario = (Inventario) this.query.setMaxResults(1).getSingleResult();
            }

            this.query = this.em.createQuery("SELECT i FROM InventarioAlmacenProducto i "
                    + "WHERE i.idInventario = :inventario AND i.baja=false", AlmacenProducto.class);
            this.query.setParameter("inventario", this.inventario);
            this.lstInventarioAlmacen = new ArrayList<>();
            this.lstInventarioAlmacen = this.query.setFirstResult(0).getResultList();
            this.lstUltimosCodigos = new ArrayList<>();
            this.lstCodigosInexistentes = new ArrayList<>();
            this.permitirActualizar = true;
            PrimeFaces.current().executeScript("PF('popinventario').show();");
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }
    }

    public void buscar_codigo(Integer noLinea) {
        try {
            if (!this.codigoBarras.trim().equals("")) {
                this.query = this.em.createQuery("SELECT p FROM AlmacenProducto p "
                        + "WHERE p.baja = false AND p.codigoBarras = :codigoBarras "
                        + "AND p.idAlmacen.baja = false "
                        + "AND p.idAlmacen = :idAlmacen "
                        + "AND p.idAlmacen.idTienda.baja = false", AlmacenProducto.class);
                this.query
                        .setParameter("codigoBarras", this.codigoBarras)
                        .setParameter("idAlmacen", this.almacen);

                if (!this.query.getResultList().isEmpty()) {
                    AlmacenProducto ap = (AlmacenProducto) this.query.setMaxResults(1).getSingleResult();
                    InventarioAlmacenProducto inventarioAlmacen = new InventarioAlmacenProducto();
                    inventarioAlmacen.setIdAlmacenProducto(ap);

                    if (this.lstInventarioAlmacen == null) {
                        this.lstInventarioAlmacen = new ArrayList<>();
                    }

                    boolean existe = false;
                    int cont = 0;
                    for (InventarioAlmacenProducto in : this.lstInventarioAlmacen) {
                        if (in.getIdAlmacenProducto().equals(inventarioAlmacen.getIdAlmacenProducto())) {
                            existe = true;
                            inventarioAlmacen = this.lstInventarioAlmacen.get(cont);
                            inventarioAlmacen.setCantidadEscaneo(inventarioAlmacen.getCantidadEscaneo().add(BigDecimal.ONE));
                            this.lstInventarioAlmacen.set(cont, inventarioAlmacen);
                            break;
                        }
                        cont++;
                    }

                    if (!existe) {
                        inventarioAlmacen.setCantidadEnAlmacen(ap.getExistencia());
                        inventarioAlmacen.setCantidadEscaneo(BigDecimal.ONE);
                        inventarioAlmacen.setIdInventario(this.inventario);
                        inventarioAlmacen.setBaja(false);
                        this.lstInventarioAlmacen.add(inventarioAlmacen);
                    }

                    // Permitir actualizar si todos los productos están en el mismo almacén
                    this.permitirActualizar = this.lstInventarioAlmacen.stream()
                            .allMatch(iap -> iap.getIdAlmacenProducto().getIdAlmacen().equals(this.almacen));

                    // Manejo de la lista de últimos códigos escaneados
                    String codigoInfo = (noLinea != null ? String.valueOf(noLinea) + " - " : "") + this.codigoBarras;
                    if (this.lstUltimosCodigos.size() >= 5) {
                        this.lstUltimosCodigos.remove(0);
                    }
                    this.lstUltimosCodigos.add(codigoInfo);

                    this.codigoBarras = "";

                } else {
                    String codigoInfo = (noLinea != null ? String.valueOf(noLinea) + " - " : "") + this.codigoBarras;
                    this.lstCodigosInexistentes.add(codigoInfo);
                    FacesUtil.addErrorMessage(null, "", this.bundleMessage.getString("producto_inexistente") + " ( " + this.codigoBarras.trim() + " )");
                    this.codigoBarras = "";
                }
            }
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void cargar_productos_inventario(Inventario inventario) {
        try {
            this.lstInventarioAlmacen = new ArrayList<>();
            this.query = this.em.createQuery("SELECT i FROM InventarioAlmacenProducto i WHERE i.idInventario = :idInventario "
                    + "AND i.baja = false "
                    + "ORDER BY i.idAlmacenProducto.idProductoColorTipoMaterial.idProducto.idMarca.nombre, "
                    + "i.idAlmacenProducto.idProductoColorTipoMaterial.idProducto.clave, "
                    + "i.idAlmacenProducto.idProductoColorTipoMaterial.idColor.nombre, "
                    + "i.idAlmacenProducto.idTalla.mex", InventarioAlmacenProducto.class);
            this.query.setParameter("idInventario", inventario);
            this.lstInventarioAlmacen = this.query.getResultList();
            for (InventarioAlmacenProducto iap : this.lstInventarioAlmacen) {
                if (iap.getIdAlmacenProducto().getIdAlmacen().equals(this.almacen)) {
                    this.permitirActualizar = true;
                } else {
                    this.permitirActualizar = false;
                    break;
                }
            }
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void upload_archivo(FileUploadEvent event) {
        FacesContext fc = FacesContext.getCurrentInstance();
        ExternalContext ec = fc.getExternalContext();

        try {
            this.archivoInventario = event.getFile();
            if (this.archivoInventario != null) {
                // Archivo temporal con nombre generado por el servidor (fuera de la raíz web)
                java.nio.file.Path tmpPath = Files.createTempFile("amx-inventario-", ".txt");
                if (this.archivoInventario.getSize() > 2L * 1024 * 1024) {
                    Files.deleteIfExists(tmpPath);
                    throw new IllegalArgumentException("Archivo de inventario demasiado grande");
                }

                // Escribir el archivo
                Files.write(tmpPath, this.archivoInventario.getContent());

                File myFile = tmpPath.toFile();

                // Usar AtomicInteger para poder incrementar la variable dentro de la lambda
                AtomicInteger noLinea = new AtomicInteger(0);

                // Leer el archivo línea por línea sin cargar todo en memoria
                try (Stream<String> myCodes = Files.lines(myFile.toPath())) {
                    myCodes.map(String::trim)
                            .filter(s -> !s.isEmpty())
                            .forEach(mycode -> {
                                int lineaActual = noLinea.incrementAndGet(); // Incrementar y obtener la línea actual
                                this.codigoBarras = mycode;
                                LOG.log(Level.INFO, mycode);
                                buscar_codigo(lineaActual);
                            });
                }

                new TaskInventarioAlmacen(em, uTx, this.lstInventarioAlmacen);

                // Eliminar archivo temporal si existe
                Files.deleteIfExists(myFile.toPath());
            }
        } catch (Exception ex) {
            LOG.log(Level.SEVERE, null, ex);
        }
    }

    public void borrar_registro_inventario(InventarioAlmacenProducto iap) {
        try {
            uTx.begin();
            iap.setBaja(true);
            this.em.merge(iap);
            this.em.flush();
            uTx.commit();
            cargar_productos_inventario(iap.getIdInventario());
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void actualizar_almacen() {
        try {
            uTx.begin();
            this.inventarioService.aplicarConteoFisico(lstInventarioAlmacen, this.usuario);
            uTx.commit();
            FacesUtil.addSuccessMessage(null, bundleMessage.getString("almacen_actualizado"), "");
        } catch (Exception ee) {
            TxUtil.rollback(uTx);
            LOG.log(Level.SEVERE, ee.getMessage(), ee);
            FacesUtil.addErrorMessage(null, "No se pudo actualizar el almacén con el conteo.", "");
        }
    }

    public void onCellEdit(CellEditEvent event) {
        Object oldValue = event.getOldValue();
        Object newValue = event.getNewValue();

        // 1. Si no hubo un cambio real de valor, no ejecutamos nada
        if (newValue == null || newValue.equals(oldValue)) {
            return;
        }

        // 2. Obtener la entidad seleccionada directamente desde la fila editada
        DataTable table = (DataTable) event.getSource();
        AlmacenProducto ap = (AlmacenProducto) table.getRowData();

        if (ap == null) {
            return;
        }

        // 3. Determinar qué columna fue editada
        String headerText = event.getColumn() != null && event.getColumn().getHeaderText() != null
                ? event.getColumn().getHeaderText().toLowerCase()
                : "";

        try {
            // CASO A: Edición de Código de Barras
            if (headerText.contains("código") || headerText.contains("codigo") || headerText.contains("barras")) {
                String nuevoCodigo = String.valueOf(newValue).trim();

                // Validar si el código de barras ya existe en otra variante de almacén activa
                Query qExiste = this.em.createQuery("SELECT a FROM AlmacenProducto a "
                        + "WHERE a.baja = false AND a.codigoBarras = :codigo "
                        + "AND a.idAlmacenProducto <> :idAlmacenProducto "
                        + "AND a.idAlmacen.baja = false AND a.idAlmacen.idTienda.baja = false", AlmacenProducto.class);
                qExiste.setParameter("codigo", nuevoCodigo);
                qExiste.setParameter("idAlmacenProducto", ap.getIdAlmacenProducto());

                if (!qExiste.getResultList().isEmpty()) {
                    FacesUtil.addErrorMessage(null, this.bundleMessage.getString("codigo_existente"), "");
                    // Revertir el valor en el modelo si ya existe
                    ap.setCodigoBarras(oldValue != null ? String.valueOf(oldValue) : null);
                    return;
                }

                // Guardar cambio de código de barras
                uTx.begin();
                ap.setCodigoBarras(nuevoCodigo);
                ap.setFechaActualizacion(new Date());
                this.em.merge(ap);
                this.em.flush();
                uTx.commit();

                FacesUtil.addSuccessMessage(null, this.bundleMessage.getString("actualizacion_satisfactoria"), "");

            } // CASO B: Edición de Cantidad Mínima o Máxima
            else if (headerText.contains("mínimo") || headerText.contains("minimo") || headerText.contains("máximo") || headerText.contains("maximo")) {

                // Validar consistencia lógica: Mínimo no puede ser mayor que Máximo
                if (ap.getCantidadMinima() != null && ap.getCantidadMaxima() != null) {
                    if (ap.getCantidadMinima().compareTo(ap.getCantidadMaxima()) > 0) {
                        FacesUtil.addErrorMessage(null, "El stock mínimo no puede ser mayor que el stock máximo.", "");

                        // Revertir el valor en memoria para mantener consistencia en la vista
                        if (headerText.contains("mínimo") || headerText.contains("minimo")) {
                            ap.setCantidadMinima(oldValue != null ? new java.math.BigDecimal(oldValue.toString()) : null);
                        } else {
                            ap.setCantidadMaxima(oldValue != null ? new java.math.BigDecimal(oldValue.toString()) : null);
                        }
                        return;
                    }
                }

                // Guardar límites de stock
                uTx.begin();
                ap.setFechaActualizacion(new Date());
                this.em.merge(ap);
                this.em.flush();
                uTx.commit();

                FacesUtil.addSuccessMessage(null, "Límite de stock actualizado correctamente.", "");
            }

        } catch (Exception ex) {
            try {
                if (uTx.getStatus() == jakarta.transaction.Status.STATUS_ACTIVE) {
                    uTx.rollback();
                }
            } catch (Exception exRollback) {
                LOG.log(Level.SEVERE, "Error al hacer rollback en onCellEdit", exRollback);
            }
            LOG.log(Level.SEVERE, "Error al actualizar celda en AlmacenProducto", ex);
            FacesUtil.addErrorMessage(null, "Ocurrió un error al guardar los cambios.", "");
        }
    }

    private void generar_reporte_excel(Almacen alm) {
        try {
            String host = MyUtil.getVariableAmbiente("main_host");
            String port = MyUtil.getVariableAmbiente("jasper_port");
            String url = MyUtil.getVariableAmbiente("path_reporte_excel");
            String nombre_reporte = "&reportUnit=/reportes/existencia_producto&P_ALMACEN=" + alm.getIdAlmacen();
            url = host + ":" + port + "/" + url + nombre_reporte;

            String fileName = "almacen_".concat(alm.getNombre()).concat(".xlsx");
            String path = FacesContext.getCurrentInstance().getExternalContext().getRealPath("/");
            path = path.concat("/tmp/");
            path = path.concat(fileName);
            InputStream in = new URL(url).openStream();
            Files.copy(in, Paths.get(path), StandardCopyOption.REPLACE_EXISTING);
            File myfile = new File(path);
            this.tmpFile = "tmp/".concat(myfile.getName());
//            this.reporteExcel = new DefaultStreamedContent(new FileInputStream(myfile), "text/plain", fileName.replace(" ", "_"));
            InputStream inf = new FileInputStream(myfile);
            this.reporteExcel = DefaultStreamedContent.builder().contentType("text/plain").
                    name(fileName.replace(" ", "_")).stream(() -> inf).build();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage(), ee);
        }
    }

    public void borrar_archivo_temporal() {
        try {
            String path = FacesContext.getCurrentInstance().getExternalContext().getRealPath("/");
            path = path.concat(this.tmpFile);
            File file = new File(path);
            if (file.exists()) {
                file.delete();
            }
        } catch (Exception ee) {
        }
    }

    public void ver_cardex(AlmacenProducto ap) {
        try {
            this.cardex_producto = ap.getIdProductoColorTipoMaterial().getIdProducto().getIdMarca().getNombre()
                    + " / "
                    + ap.getIdProductoColorTipoMaterial().getIdProducto().getClave()
                    + " / "
                    + ap.getIdProductoColorTipoMaterial().getIdColor().getNombre()
                    + " / "
                    + ap.getIdTalla().getMex();
            /**
             * Entrada de producto
             */
            this.query = this.em.createNamedQuery("VCardexEntradaProducto.findByIdAlmacenProducto", VCardexEntradaProducto.class)
                    .setParameter("idAlmacenProducto", ap.getIdAlmacenProducto());
            this.lstCardexEntradaProducto = new ArrayList<>();
            this.lstCardexEntradaProducto = this.query.getResultList();

            /**
             * Salida de producto
             */
            this.query = this.em.createNamedQuery("VCardexSalidaProducto.findByIdAlmacenProducto", VCardexSalidaProducto.class)
                    .setParameter("idAlmacenProducto", ap.getIdAlmacenProducto());
            this.lstCardexSalidaProducto = new ArrayList<>();
            this.lstCardexSalidaProducto = this.query.getResultList();

            PrimeFaces.current().executeScript("PF('popcardex').show();");
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }
    }

    public StreamedContent getDescargar_reporte() {
        generar_reporte_excel(this.almacen);
        return this.reporteExcel;
    }

    public String obtener_encabezado(String talla) {
        if (talla == null || talla.equals("Total")) {
            return "Total";
        }
        // Si viene en formato "MEX_ID", extraemos solo la talla para la vista
        if (talla.contains("_")) {
            return talla.split("_")[0];
        }
        return talla;
    }

    public void cargar_almacen_producto_edit(String ap) {
        try {
            int idAlmacenProducto = Integer.parseInt(ap.substring(ap.indexOf("_") + 1));

            PrimeFaces current = PrimeFaces.current();
            this.lstAlmacenProducto = new ArrayList<>();
            this.lstPctm = new ArrayList<>();

            this.query = this.em.createQuery("SELECT p FROM AlmacenProducto p WHERE p.baja = false AND p.idAlmacenProducto = :idAlmacenProducto "
                    + "ORDER BY p.idProductoColorTipoMaterial.idProducto.idMarca.nombre, p.idProductoColorTipoMaterial.idProducto.clave, "
                    + "p.idProductoColorTipoMaterial.idTipoMaterial.nombre, p.idProductoColorTipoMaterial.idColor.nombre, p.idTalla.mex",
                    AlmacenProducto.class);
            this.query.setParameter("idAlmacenProducto", idAlmacenProducto);
            this.lstAlmacenProducto = this.query.setFirstResult(0).getResultList();

            // ASIGNACIÓN CLAVE: Se asigna el almacenProducto seleccionado y su relación PCTM
            if (!this.lstAlmacenProducto.isEmpty()) {
                this.almacenProducto = this.lstAlmacenProducto.get(0);
            }

            current.executeScript("PF('popalmacen_producto').show();");
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }
    }

    public void actualizarSubtabla() {
        try {
            if (this.almacenProducto != null && this.almacenProducto.getIdProductoColorTipoMaterial() != null) {
                // Vuelve a calcular y cargar la matriz/mapa para la subtabla expandida (dtAlmProd)
                cargarDetalleProducto(this.almacenProducto.getIdProductoColorTipoMaterial());
            }
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, "Error al actualizar la subtabla al cerrar modal: {0}", ee.getMessage());
        }
    }

    public void agregar_talla() {
        String ap = this.lstEncabezados.get(0);
        int idAlmacenProducto = Integer.parseInt(ap.substring(ap.indexOf("_") + 1, ap.length()));
        AlmacenProducto almProd = this.em.createQuery("SELECT a FROM AlmacenProducto a WHERE a.idAlmacenProducto = :idAlmacenProducto", AlmacenProducto.class)
                .setParameter("idAlmacenProducto", idAlmacenProducto)
                .getSingleResult();
        this.almacenProducto = new AlmacenProducto();
        this.almacenProducto.setBaja(Boolean.FALSE);
        this.almacenProducto.setIdAlmacen(almProd.getIdAlmacen());
        this.almacenProducto.setIdProductoColorTipoMaterial(almProd.getIdProductoColorTipoMaterial());
        this.almacenProducto.setCantidadMaxima(BigDecimal.ZERO);
        this.almacenProducto.setCantidadMinima(BigDecimal.ZERO);

        this.lstTallas = this.tallaBean.cargarTallass(almProd.getIdTalla().getIdTipoTalla(), false);
        PrimeFaces.current().executeScript("PF('poptalla').show();");
    }

    public void guardar_talla() {
        this.almacenProducto.setFechaActualizacion(new Date());
        try {
            /**
             * Se verifica que la selección no exista. En caso de que ya esté
             * registrada no se hace nada
             */
            Query q = this.em.createQuery("SELECT a FROM AlmacenProducto a WHERE a.idProductoColorTipoMaterial = :idPctm AND a.idTalla = :talla AND a.idAlmacen.idTienda = :idTienda", AlmacenProducto.class)
                    .setParameter("idPctm", this.almacenProducto.getIdProductoColorTipoMaterial())
                    .setParameter("talla", this.almacenProducto.getIdTalla())
                    .setParameter("idTienda", this.almacenProducto.getIdAlmacen().getIdTienda());

            if (q.getResultList().isEmpty()) {
                uTx.begin();
                this.em.persist(this.almacenProducto);
                this.em.flush();
                uTx.commit();
                this.cargarDetalleProducto(this.almacenProducto.getIdProductoColorTipoMaterial());
                FacesUtil.addSuccessMessage(null, this.bundleMessage.getString("registro_satisfactorio"), "");
                PrimeFaces.current().executeScript("PF('poptalla').hide();");
            } else {
                this.cargarDetalleProducto(this.almacenProducto.getIdProductoColorTipoMaterial());
                AlmacenProducto ap = (AlmacenProducto) q.getSingleResult();
                if (ap.getIdAlmacen().getIdAlmacen() == this.almacenProducto.getIdAlmacen().getIdAlmacen()) {
                    FacesUtil.addErrorMessage(null, this.bundleMessage.getString("producto_existente_almacen_nombre") + " " + ap.getIdAlmacen().getNombre(), "");
                } else {
                    FacesUtil.addErrorMessage(null, this.bundleMessage.getString("producto_existente_almacen"), "");
                }

                PrimeFaces.current().executeScript("PF('poptalla').hide();");
            }
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, "Error guardar la talla: {0}", ee.getMessage());
        }
    }

    public List<AlmacenProducto> obtenerProductosEnStockCritico(Empresa empresa, Almacen almacen) {
        StringBuilder jpql = new StringBuilder();
        jpql.append("SELECT ap FROM AlmacenProducto ap ");
        jpql.append("JOIN FETCH ap.idAlmacen a ");
        jpql.append("JOIN FETCH ap.idProductoColorTipoMaterial pctm ");
        jpql.append("JOIN FETCH pctm.idProducto p ");
        jpql.append("JOIN FETCH p.idMarca m ");
        jpql.append("WHERE p.idEmpresa = :empresa ");
        jpql.append("AND ap.baja = false ");
        jpql.append("AND ap.cantidadMinima IS NOT NULL ");
        jpql.append("AND ap.existencia <= ap.cantidadMinima "); // Regla de alerta

        if (almacen != null) {
            jpql.append("AND ap.idAlmacen = :almacen ");
        }
        jpql.append("ORDER BY ap.existencia ASC");

        TypedQuery<AlmacenProducto> q = em.createQuery(jpql.toString(), AlmacenProducto.class);
        q.setParameter("empresa", empresa);
        if (almacen != null) {
            q.setParameter("almacen", almacen);
        }

        return q.getResultList();
    }
}
