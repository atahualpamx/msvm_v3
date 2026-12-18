package com.misistemavendemas.bean;

import com.misistemavendemas.entities.Menu;
import com.misistemavendemas.entities.PlanVenta;
import com.misistemavendemas.auditoria.AuditoriaUtil;
import com.misistemavendemas.entities.Usuario;
import com.misistemavendemas.services.BitacoraService;
import com.misistemavendemas.util.FacesUtil;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.ResourceBundle;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import jakarta.faces.context.ExternalContext;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import jakarta.transaction.SystemException;
import jakarta.transaction.UserTransaction;
import org.primefaces.PrimeFaces;
import org.primefaces.model.CheckboxTreeNode;
import org.primefaces.model.TreeNode;

/**
 * ManagedBean unificado para la administración de Planes de Venta y sus Permisos/Módulos.
 * 
 * @author ATahualpa
 */
@ViewScoped
@Named("planVentaBean")
public class PlanVentaBean implements Serializable {

    private static final Logger LOG = Logger.getLogger(PlanVentaBean.class.getCanonicalName());

    @PersistenceContext(unitName = "amx-corePU")
    private EntityManager em;

    @Resource
    private UserTransaction uTx;

    @Inject
    private BitacoraService bitacoraService;

    private ResourceBundle bundleMessage;
    /** Empresas cuya suscripción vigente usa cada plan, y módulos asignados por plan (para la tabla). */
    private Map<Integer, Long> empresasPorPlan = new HashMap<>();
    private Map<Integer, Long> modulosPorPlan = new HashMap<>();
    /** Foto del plan al abrir la edición, para la bitácora. */
    private Map<String, String> fotoAntes;
    private Query query = null;
    private PlanVenta planVenta;
    private Usuario usuario;
    private List<PlanVenta> lstPlanVenta;

    // Estructura del árbol de menús/módulos
    private TreeNode rootNode;
    private TreeNode[] selectedNodes;

    // --- GETTERS Y SETTERS ---

    public PlanVenta getPlanVenta() {
        return planVenta;
    }

    public void setPlanVenta(PlanVenta planVenta) {
        this.planVenta = planVenta;
    }

    public List<PlanVenta> getLstPlanVenta() {
        return lstPlanVenta;
    }

    public void setLstPlanVenta(List<PlanVenta> lstPlanVenta) {
        this.lstPlanVenta = lstPlanVenta;
    }

    public TreeNode getRootNode() {
        return rootNode;
    }

    public void setRootNode(TreeNode rootNode) {
        this.rootNode = rootNode;
    }

    public TreeNode[] getSelectedNodes() {
        return selectedNodes;
    }

    public void setSelectedNodes(TreeNode[] selectedNodes) {
        this.selectedNodes = selectedNodes;
    }

    // --- CONSTRUCTOR & INIT ---

    public PlanVentaBean() {
        this.planVenta = new PlanVenta();
    }

    @PostConstruct
    void init() {
        try {
            FacesContext fc = FacesContext.getCurrentInstance();
            ExternalContext ec = fc.getExternalContext();
            
            if (!verificarSesion(fc, ec)) {
                return; // Se detiene la ejecución del init si no hay sesión activa
            }
            
            this.bundleMessage = ResourceBundle.getBundle("mensaje", fc.getViewRoot().getLocale());
            ec.getSession(true);
            ec.getFlash().setKeepMessages(true);
            
            cargarPlanes();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage(), ee);
        }
    }

    public void cargarPlanes() {
        try {
            this.query = this.em.createQuery("SELECT p FROM PlanVenta p WHERE p.baja = false ORDER BY p.nombre", PlanVenta.class);
            this.lstPlanVenta = this.query.getResultList();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage(), ee);
        }
        cargarConteos();
    }

    private void cargarConteos() {
        empresasPorPlan = new HashMap<>();
        modulosPorPlan = new HashMap<>();
        try {
            // Solo cuenta la suscripción vigente (la más reciente) de cada empresa
            List<Object[]> r = em.createQuery("SELECT s.idPlanVenta.idPlanVenta, COUNT(s) FROM EmpresaSuscripcion s "
                    + "WHERE s.idSuscripcion = (SELECT MAX(s2.idSuscripcion) FROM EmpresaSuscripcion s2 WHERE s2.idEmpresa = s.idEmpresa) "
                    + "GROUP BY s.idPlanVenta.idPlanVenta", Object[].class).getResultList();
            for (Object[] o : r) {
                empresasPorPlan.put(((Number) o[0]).intValue(), ((Number) o[1]).longValue());
            }
        } catch (Exception ee) {
            LOG.log(Level.WARNING, "No se pudo contar empresas por plan", ee);
        }
        try {
            List<Object[]> r = em.createNativeQuery("SELECT idPlanVenta, COUNT(*) FROM PlanVentaMenu GROUP BY idPlanVenta").getResultList();
            for (Object[] o : r) {
                modulosPorPlan.put(((Number) o[0]).intValue(), ((Number) o[1]).longValue());
            }
        } catch (Exception ee) {
            LOG.log(Level.WARNING, "No se pudo contar módulos por plan", ee);
        }
    }

    public long empresasDe(PlanVenta p) {
        return p == null || p.getIdPlanVenta() == null ? 0 : empresasPorPlan.getOrDefault(p.getIdPlanVenta(), 0L);
    }

    public long modulosDe(PlanVenta p) {
        return p == null || p.getIdPlanVenta() == null ? 0 : modulosPorPlan.getOrDefault(p.getIdPlanVenta(), 0L);
    }

    // --- ACCIONES DE FORMULARIO ---

    public void nuevo_plan() {
        this.planVenta = new PlanVenta();
        this.planVenta.setMaxUsuarios(1);
        this.planVenta.setMaxTiendas(1);
        this.planVenta.setMaxAlmacenes(1);
        this.planVenta.setPermiteMultiplesCajas(false);
        this.planVenta.setPermiteModificarPrecio(false);
        this.planVenta.setBaja(false);
        
        // Cargar árbol de menús limpio para el nuevo plan
        cargarMenusPlan();

        PrimeFaces.current().executeScript("PF('popplan').show();");
    }

    public void editar_plan(PlanVenta planVenta) {
        this.planVenta = planVenta;
        this.fotoAntes = AuditoriaUtil.foto(planVenta);
        
        // Cargar árbol de menús marcando los permisos guardados previamente
        cargarMenusPlan();

        PrimeFaces.current().executeScript("PF('popplan').show();");
    }

    /** Crea un plan nuevo con los mismos límites y módulos de otro (queda sin guardar hasta pulsar Guardar). */
    public void duplicar_plan(PlanVenta origen) {
        nuevo_plan();
        if (origen == null) {
            return;
        }
        PlanVenta nuevo = this.planVenta;
        nuevo.setNombre(origen.getNombre() + " (copia)");
        nuevo.setDescripcion(origen.getDescripcion());
        nuevo.setPrecioMensual(origen.getPrecioMensual());
        nuevo.setMaxUsuarios(origen.getMaxUsuarios());
        nuevo.setMaxTiendas(origen.getMaxTiendas());
        nuevo.setMaxAlmacenes(origen.getMaxAlmacenes());
        nuevo.setPermiteMultiplesCajas(origen.getPermiteMultiplesCajas());
        nuevo.setPermiteModificarPrecio(origen.getPermiteModificarPrecio());
        // Reutiliza el árbol: marca los módulos del plan original y vuelve al plan nuevo
        this.planVenta = origen;
        cargarMenusPlan();
        this.planVenta = nuevo;
    }

    /** Devuelve el mensaje del primer problema de datos, o null si todo está bien. */
    private String validar() {
        PlanVenta p = this.planVenta;
        if (p.getNombre() == null || p.getNombre().trim().isEmpty()) {
            return "Escriba el nombre del plan";
        }
        p.setNombre(p.getNombre().trim());
        if (p.getPrecioMensual() == null || p.getPrecioMensual().signum() < 0) {
            return "El precio mensual no puede ser negativo";
        }
        if (!limiteValido(p.getMaxUsuarios()) || !limiteValido(p.getMaxTiendas()) || !limiteValido(p.getMaxAlmacenes())) {
            return "Los límites deben ser 1 o más, o -1 para ilimitado";
        }
        Long dup = em.createQuery("SELECT COUNT(x) FROM PlanVenta x WHERE x.baja = false AND UPPER(x.nombre) = :n "
                + "AND (:id IS NULL OR x.idPlanVenta <> :id)", Long.class)
                .setParameter("n", p.getNombre().toUpperCase()).setParameter("id", p.getIdPlanVenta()).getSingleResult();
        if (dup != null && dup > 0) {
            return "Ya existe un plan con ese nombre";
        }
        if (this.selectedNodes == null || this.selectedNodes.length == 0) {
            return "Seleccione al menos un módulo en la pestaña Módulos y Permisos";
        }
        return null;
    }

    private static boolean limiteValido(int v) {
        return v == -1 || v >= 1;
    }

    public void guardar() {
        String problema = validar();
        if (problema != null) {
            FacesUtil.addErrorMessage(null, problema, "");
            return; // el diálogo se queda abierto para corregir
        }
        boolean ok = this.planVenta.getIdPlanVenta() == null ? crear() : actualizar();
        cargarPlanes();
        if (ok) {
            PrimeFaces.current().executeScript("PF('popplan').hide();");
        }
    }

    private boolean crear() {
        try {
            uTx.begin();
            this.planVenta.setBaja(false);
            this.em.persist(this.planVenta);
            this.em.flush();

            // Guardar los permisos/módulos seleccionados para el nuevo plan
            guardarPermisosPlan();

            uTx.commit();
            bitacoraService.registrarAlta("PLAN_CREADO", "PlanVenta", this.planVenta.getIdPlanVenta(), AuditoriaUtil.foto(this.planVenta));
            FacesUtil.addSuccessMessage(null, this.bundleMessage.getString("registro_satisfactorio"), "");
            return true;
        } catch (Exception ee) {
            try {
                if (uTx.getStatus() == jakarta.transaction.Status.STATUS_ACTIVE) {
                    uTx.rollback();
                }
            } catch (SystemException ex) {
                LOG.log(Level.SEVERE, null, ex);
            }
            LOG.log(Level.SEVERE, ee.getMessage(), ee);
            FacesUtil.addErrorMessage(null, this.bundleMessage.getString("error_guardar"), "");
            return false;
        }
    }

    private boolean actualizar() {
        try {
            uTx.begin();
            this.em.merge(this.planVenta);
            this.em.flush();

            // Guardar los permisos/módulos actualizados
            guardarPermisosPlan();

            uTx.commit();
            bitacoraService.registrarCambio("PLAN_ACTUALIZADO", "PlanVenta", this.planVenta.getIdPlanVenta(),
                    this.fotoAntes != null ? this.fotoAntes : new HashMap<String, String>(), AuditoriaUtil.foto(this.planVenta));
            FacesUtil.addSuccessMessage(null, this.bundleMessage.getString("actualizacion_satisfactoria"), "");
            return true;
        } catch (Exception ee) {
            try {
                if (uTx.getStatus() == jakarta.transaction.Status.STATUS_ACTIVE) {
                    uTx.rollback();
                }
            } catch (SystemException ex) {
                LOG.log(Level.SEVERE, null, ex);
            }
            LOG.log(Level.SEVERE, ee.getMessage(), ee);
            FacesUtil.addErrorMessage(null, this.bundleMessage.getString("error_guardar"), "");
            return false;
        }
    }

    public void borrar_plan(PlanVenta plan) {
        long uso = empresasDe(plan);
        if (uso > 0) {
            FacesUtil.addErrorMessage(null, "No se puede dar de baja: " + uso
                    + " empresa(s) tienen este plan. Cámbielas de plan primero.", "");
            return;
        }
        try {
            uTx.begin();
            plan.setBaja(true);
            this.em.merge(plan);
            this.em.flush();
            uTx.commit();
            bitacoraService.registrar("PLAN_BAJA", "PlanVenta", plan.getIdPlanVenta(), "baja=false", "baja=true");
            cargarPlanes();
            FacesUtil.addSuccessMessage(null, this.bundleMessage.getString("registro_baja"), "");
        } catch (Exception ee) {
            try {
                if (uTx.getStatus() == jakarta.transaction.Status.STATUS_ACTIVE) {
                    uTx.rollback();
                }
            } catch (SystemException ex) {
                LOG.log(Level.SEVERE, null, ex);
            }
            LOG.log(Level.SEVERE, ee.getMessage(), ee);
            FacesUtil.addErrorMessage(null, this.bundleMessage.getString("error_guardar"), "");
        }
    }

    // --- LÓGICA DE MÓDULOS / MENÚS ---

    /**
     * Carga el árbol completo de menús y selecciona los que corresponden al planVenta activo.
     */
    public void cargarMenusPlan() {
        try {
            // 1. Generar la estructura completa del árbol de menús
            this.rootNode = generarMenuTree();

            if (this.planVenta == null || this.planVenta.getIdPlanVenta() == null) {
                this.selectedNodes = null;
                return;
            }

            // 2. Obtener los IDs de menús asignados actualmente al plan
            this.query = this.em.createNativeQuery("SELECT idMenu FROM PlanVentaMenu WHERE idPlanVenta = ?");
            this.query.setParameter(1, this.planVenta.getIdPlanVenta());
            List<Number> idsAsignados = this.query.getResultList();

            Set<Integer> setIdsAsignados = new HashSet<>();
            for (Number id : idsAsignados) {
                setIdsAsignados.add(id.intValue());
            }

            // 3. Seleccionar los nodos correspondientes en el árbol
            List<TreeNode> seleccionados = new ArrayList<>();
            for (Integer idMenu : setIdsAsignados) {
                Menu menuTmp = new Menu();
                menuTmp.setIdMenu(idMenu);
                marcarNodoSeleccionado(this.rootNode, menuTmp, seleccionados);
            }

            this.selectedNodes = seleccionados.toArray(new TreeNode[0]);

        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage(), ee);
        }
    }

    /**
     * Construye y retorna la estructura en árbol jerárquica para todos los menús activos.
     */
    public TreeNode generarMenuTree() {
        TreeNode menuTree = new CheckboxTreeNode();
        this.query = this.em.createQuery("SELECT m FROM Menu m WHERE m.baja = false ORDER BY m.descripcion", Menu.class);
        List<Menu> lstMenu = this.query.getResultList();

        if (!lstMenu.isEmpty()) {
            MenuTree(menuTree, 0, lstMenu);
        }

        return menuTree;
    }

    /**
     * Método recursivo auxiliar para armar N-niveles de jerarquía padre e hijos.
     */
    private void MenuTree(TreeNode model, Integer idPadre, List<Menu> lstMenu) {
        try {
            List<Menu> lstHijos = new ArrayList<>();
            for (Menu m : lstMenu) {
                Integer padre = (m.getMenuPadre() == null) ? 0 : m.getMenuPadre();
                if (Objects.equals(padre, idPadre)) {
                    lstHijos.add(m);
                }
            }

            if (lstHijos.isEmpty()) {
                return;
            }

            for (Menu hijo : lstHijos) {
                TreeNode subNodo = new CheckboxTreeNode(hijo, model);
                subNodo.setExpanded(true);
                MenuTree(subNodo, hijo.getIdMenu(), lstMenu);
            }
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }
    }

    private void marcarNodoSeleccionado(TreeNode nodoPadre, Menu menuABuscar, List<TreeNode> seleccionados) {
        if (nodoPadre == null || menuABuscar == null) {
            return;
        }

        for (Object item : nodoPadre.getChildren()) {
            TreeNode child = (TreeNode) item;
            Menu menuActual = (Menu) child.getData();

            if (menuActual != null && Objects.equals(menuActual.getIdMenu(), menuABuscar.getIdMenu())) {
                if (child.isLeaf()) {
                    child.setSelected(true);
                    if (!seleccionados.contains(child)) {
                        seleccionados.add(child);
                    }
                }
            } else if (child.getChildCount() > 0) {
                // Si el nodo actual no es el buscado, continuamos la búsqueda recursiva en sus hijos
                marcarNodoSeleccionado(child, menuABuscar, seleccionados);
            }
        }
    }

    /**
     * Persiste la relación entre el plan de venta y los menús seleccionados (incluyendo ancestros/padres).
     * Se invoca dentro de la misma transacción en crear() y actualizar().
     */
    private void guardarPermisosPlan() {
        if (this.planVenta == null || this.planVenta.getIdPlanVenta() == null) {
            return;
        }

        // 1. Limpiar asignaciones previas del plan de venta
        Query qDelete = this.em.createNativeQuery("DELETE FROM PlanVentaMenu WHERE idPlanVenta = ?");
        qDelete.setParameter(1, this.planVenta.getIdPlanVenta());
        qDelete.executeUpdate();

        // 2. Extraer menús e incluir padres automáticamente si se seleccionó un hijo
        Set<Integer> idsAInsertar = new HashSet<>();
        if (this.selectedNodes != null) {
            for (TreeNode node : this.selectedNodes) {
                Menu m = (Menu) node.getData();
                if (m != null && m.getIdMenu() != null) {
                    agregarMenuYAncestros(m, idsAInsertar);
                }
            }
        }

        // 3. Insertar relaciones en PlanVentaMenu
        for (Integer idMenu : idsAInsertar) {
            Query qInsert = this.em.createNativeQuery("INSERT INTO PlanVentaMenu (idPlanVenta, idMenu) VALUES (?, ?)");
            qInsert.setParameter(1, this.planVenta.getIdPlanVenta());
            qInsert.setParameter(2, idMenu);
            qInsert.executeUpdate();
        }
    }

    /**
     * Agrega el ID del menú y recorre recursivamente sus menús padre hacia arriba
     * para asegurar la correcta navegación en submenús.
     */
    private void agregarMenuYAncestros(Menu menu, Set<Integer> conjuntoIds) {
        if (menu == null) {
            return;
        }

        conjuntoIds.add(menu.getIdMenu());

        if (menu.getMenuPadre() != null && menu.getMenuPadre() > 0) {
            try {
                Menu menuPadre = this.em.find(Menu.class, menu.getMenuPadre());
                if (menuPadre != null && !conjuntoIds.contains(menuPadre.getIdMenu())) {
                    agregarMenuYAncestros(menuPadre, conjuntoIds);
                }
            } catch (Exception e) {
                LOG.log(Level.SEVERE, "Error al buscar el menú padre ID: " + menu.getMenuPadre(), e);
            }
        }
    }
    
    /**
     * Valida que exista la sesión HTTP y el atributo del usuario autenticado.
     * Si la sesión expiró o el usuario no existe, redirige a la página de inicio/login.
     */
    private boolean verificarSesion(FacesContext fc, ExternalContext ec) {
        try {
            jakarta.servlet.http.HttpSession session = (jakarta.servlet.http.HttpSession) ec.getSession(false);
            
            if (session != null) {
                this.usuario = (Usuario) session.getAttribute("amxUsr");
            }

            if (this.usuario == null) {
                // Redirección directa al login/pantalla principal si la sesión no es válida
                ec.redirect(ec.getRequestContextPath() + "/faces/index.xhtml");
                fc.responseComplete(); // Finaliza el ciclo de vida de JSF para evitar procesamientos adicionales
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
    
    public String cerrarSesion() {
        try {
            FacesContext fc = FacesContext.getCurrentInstance();
            ExternalContext ec = fc.getExternalContext();

            // 1. Invalida la sesión HTTP actual y destruye los beans en SessionScoped
            ec.invalidateSession();

            // 2. Redirección limpia a login.xhtml
            return "/admin/login.xhtml?faces-redirect=true";
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error al cerrar la sesión", e);
            return "/admin/login.xhtml?faces-redirect=true";
        }
    }
}