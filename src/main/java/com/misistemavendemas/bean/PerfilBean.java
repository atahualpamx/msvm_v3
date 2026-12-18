package com.misistemavendemas.bean;

import com.misistemavendemas.entities.Empresa;
import com.misistemavendemas.entities.EmpresaSuscripcion;
import com.misistemavendemas.util.FacesUtil;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.ResourceBundle;
import java.util.logging.Level;
import java.util.logging.Logger;
import jakarta.annotation.PostConstruct;
import jakarta.inject.Named;
import jakarta.faces.view.ViewScoped;
import jakarta.faces.context.FacesContext;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import com.misistemavendemas.entities.Menu;
import com.misistemavendemas.entities.Perfil;
import com.misistemavendemas.entities.PlanVenta;
import com.misistemavendemas.entities.Usuario;
import java.util.HashSet;
import java.util.Set;
import jakarta.annotation.Resource;
import jakarta.faces.context.ExternalContext;
import jakarta.persistence.PersistenceContext;
import jakarta.servlet.http.HttpSession;
import jakarta.transaction.SystemException;
import jakarta.transaction.UserTransaction;
import org.primefaces.PrimeFaces;
import org.primefaces.model.CheckboxTreeNode;
import org.primefaces.model.TreeNode;

@ViewScoped
@Named("perfilBean")
public class PerfilBean implements Serializable {

    private static final Logger LOG = Logger.getLogger(PerfilBean.class.getName());

    @PersistenceContext(unitName = "amx-corePU")
    private EntityManager em;

    @Resource
    private UserTransaction uTx;

    private ResourceBundle bundle;
    private Query query = null;
    private Perfil perfil;
    private Usuario usuario;
    private List<Perfil> lstPerfil;
    private TreeNode menus;
    private TreeNode[] menusSeleccionados;

    public Perfil getPerfil() { return perfil; }
    public void setPerfil(Perfil perfil) { this.perfil = perfil; }

    public List<Perfil> getLstPerfil() { return lstPerfil; }
    public void setLstPerfil(List<Perfil> lstPerfil) { this.lstPerfil = lstPerfil; }

    public TreeNode getMenus() { return menus; }
    public void setMenus(TreeNode menus) { this.menus = menus; }

    public TreeNode[] getMenusSeleccionados() { return menusSeleccionados; }
    public void setMenusSeleccionados(TreeNode[] menusSeleccionados) { this.menusSeleccionados = menusSeleccionados; }

    public PerfilBean() { }

    @PostConstruct
    public void init() {
        FacesContext fc = FacesContext.getCurrentInstance();
        this.bundle = ResourceBundle.getBundle("mensaje", fc.getViewRoot().getLocale());
        ExternalContext ec = fc.getExternalContext();
        ec.getSession(true);
        ec.getFlash().setKeepMessages(true);
        HttpSession session = (HttpSession) ec.getSession(false);
        usuario = (Usuario) session.getAttribute("amxUsr");
        cargar_perfiles();
    }

    public void editar_perfil(Perfil perfil) {
        try {
            // Re-obtener Perfil y forzar la carga de su menuList
            this.perfil = this.em.find(Perfil.class, perfil.getIdPerfil());
            if (this.perfil.getMenuList() != null) {
                this.perfil.getMenuList().size(); // Fuerza la inicialización de la colección
            }

            // 1. Generar la estructura del árbol
            this.menus = this.generarMenuTree();

            // 2. Marcar en el árbol los menús que ya tiene el perfil asignados
            seleccionarMenusAsignados();

            PrimeFaces.current().executeScript("PF('popperfil').show();");
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }
    }

    private void seleccionarMenusAsignados() {
        try {
            List<TreeNode> seleccionados = new ArrayList<>();
            List<Menu> menusAsignados = this.perfil.getMenuList();

            if (menusAsignados != null && !menusAsignados.isEmpty()) {
                for (Menu m : menusAsignados) {
                    marcarNodoSeleccionado(this.menus, m, seleccionados);
                }
            }

            this.menusSeleccionados = seleccionados.toArray(new TreeNode[0]);
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }
    }

    ///
    private void marcarNodoSeleccionado(TreeNode nodoPadre, Menu menuABuscar, List<TreeNode> seleccionados) {
        if (nodoPadre == null) {
            return;
        }

        for (Object item : nodoPadre.getChildren()) {
            TreeNode child = (TreeNode) item;
            Menu menuActual = (Menu) child.getData();

            if (menuActual != null && Objects.equals(menuActual.getIdMenu(), menuABuscar.getIdMenu())) {
                if (child.getChildCount() == 0) {
                    child.setSelected(true);
                    if (!seleccionados.contains(child)) {
                        seleccionados.add(child);
                    }
                }
            }

            if (child.getChildCount() > 0) {
                marcarNodoSeleccionado(child, menuABuscar, seleccionados);
            }
        }
    }

    public void guardar() {
        if (this.perfil.getIdPerfil() == null) {
            crear();
        } else {
            actualizar();
        }
    }

    /**
     * Recorre el árbol 'menus' completo en lugar de confiar únicamente en 'menusSeleccionados', 
     * garantizando que los nodos seleccionados/parciales se capturen correctamente.
     */
    private List<Menu> extraerMenusDeNodosSeleccionados() {
        Set<Menu> conjuntoMenus = new HashSet<>();

        // Método robusto: Recorrer recursivamente desde la raíz del árbol
        if (this.menus != null) {
            recolectarNodosSeleccionados(this.menus, conjuntoMenus);
        }

        return new ArrayList<>(conjuntoMenus);
    }

    private void recolectarNodosSeleccionados(TreeNode nodoPadre, Set<Menu> conjuntoMenus) {
        if (nodoPadre == null) {
            return;
        }

        for (Object item : nodoPadre.getChildren()) {
            TreeNode child = (TreeNode) item; // Casteo explícito

            if (child.isSelected() || child.isPartialSelected()) {
                if (child.getData() instanceof Menu) {
                    Menu m = (Menu) child.getData();
                    agregarMenuYAncestros(m, conjuntoMenus);
                }
            }

            if (child.getChildCount() > 0) {
                recolectarNodosSeleccionados(child, conjuntoMenus);
            }
        }
    }

    private void agregarMenuYAncestros(Menu menu, Set<Menu> conjuntoMenus) {
        if (menu == null) return;

        conjuntoMenus.add(menu);

        if (menu.getMenuPadre() != null && menu.getMenuPadre() > 0) {
            try {
                Menu menuPadre = this.em.find(Menu.class, menu.getMenuPadre());
                if (menuPadre != null && !conjuntoMenus.contains(menuPadre)) {
                    agregarMenuYAncestros(menuPadre, conjuntoMenus);
                }
            } catch (Exception e) {
                LOG.log(Level.SEVERE, "Error al buscar el menu padre ID: " + menu.getMenuPadre(), e);
            }
        }
    }

    private void crear() {
        try {
            uTx.begin();
            this.perfil.setMenuList(extraerMenusDeNodosSeleccionados());
            this.em.persist(this.perfil);
            this.em.flush();
            uTx.commit();

            cargar_perfiles();
            PrimeFaces.current().executeScript("PF('popperfil').hide();");
            FacesUtil.addSuccessMessage(null, this.bundle.getString("registro_satisfactorio"), "");
        } catch (Exception ee) {
            try {
                uTx.rollback();
            } catch (Exception ex) {
                LOG.log(Level.SEVERE, null, ex);
            }
            LOG.log(Level.SEVERE, "Error en crear(): ", ee);
        }
    }

    private void actualizar() {
        try {
            uTx.begin();
            List<Menu> nuevosMenus = extraerMenusDeNodosSeleccionados();

            // 1. Reasociar la entidad al contexto JPA
            Perfil perfilManaged = this.em.find(Perfil.class, this.perfil.getIdPerfil());
            perfilManaged.setDescripcion(this.perfil.getDescripcion());
            perfilManaged.setModificaPrecio(this.perfil.getModificaPrecio());

            // 2. Modificar la lista administrada existente en lugar de reemplazar la referencia
            if (perfilManaged.getMenuList() == null) {
                perfilManaged.setMenuList(new ArrayList<>());
            } else {
                perfilManaged.getMenuList().clear(); // Forzar borrado de relaciones anteriores
            }

            perfilManaged.getMenuList().addAll(nuevosMenus); // Agregar los nuevos menús seleccionados
        
            this.em.merge(perfilManaged);
            this.em.flush();
            uTx.commit();

            cargar_perfiles();
            PrimeFaces.current().executeScript("PF('popperfil').hide();");
            FacesUtil.addSuccessMessage(null, this.bundle.getString("actualizacion_satisfactoria"), "");
        } catch (Exception ee) {
            try {
                if (uTx != null) uTx.rollback();
            } catch (Exception ex) {
                LOG.log(Level.SEVERE, "Error en rollback", ex);
            }
            LOG.log(Level.SEVERE, "Error en actualizar(): ", ee);
            FacesUtil.addErrorMessage(null, ee.getMessage(), "");
        }
    }
    
    public void borrar_perfil(Perfil perfil) {
        try {
            uTx.begin();
            perfil.setBaja(Boolean.TRUE);
            this.em.merge(perfil);
            uTx.commit();
            cargar_perfiles();
            FacesUtil.addSuccessMessage(null, bundle.getString("registro_baja"), "");
        } catch (Exception ee) {
            try {
                uTx.rollback();
                LOG.log(Level.SEVERE, null, ee);
            } catch (IllegalStateException ex) {
                Logger.getLogger(PerfilBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SecurityException ex) {
                Logger.getLogger(PerfilBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SystemException ex) {
                Logger.getLogger(PerfilBean.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }

    public void nuevo_perfil() {
        try {
            this.perfil = new Perfil();
            this.perfil.setIdEmpresa(this.usuario.getIdEmpresa());
            this.menusSeleccionados = null;
            this.menus = this.generarMenuTree();
            PrimeFaces.current().executeScript("PF('popperfil').show();");
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }
    }

    public void cargar_perfiles() {
        try {
            this.query = this.em.createQuery("SELECT p FROM Perfil p WHERE p.baja = false "
                    + "AND p.idEmpresa = :empresa ORDER BY p.descripcion", Perfil.class);
            this.query.setParameter("empresa", this.usuario.getIdEmpresa());
            this.lstPerfil = this.query.getResultList();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }
    }

    public TreeNode generarMenuTree() {
        TreeNode menuTree = new CheckboxTreeNode();
        List<Menu> lstMenu = new ArrayList<>();

        try {
            Empresa empresa = (this.usuario != null) ? this.usuario.getIdEmpresa() : null;

            // Obtenemos la suscripción activa más reciente de la empresa
           

            // Validar si es superusuario, no tiene empresa o no tiene una suscripción/plan activo vigente
            if (Boolean.TRUE.equals(this.usuario.getSuper1())
                    || empresa == null
                    || empresa.getSuscripcion() == null
                    || empresa.getSuscripcion().getIdPlanVenta() == null
                    || !"ACTIVA".equalsIgnoreCase(empresa.getSuscripcion().getIdEstatusSuscripcion().getNombre())) {

                // Cargar todos los menús si no hay restricciones de plan
                this.query = em.createQuery("SELECT m FROM Menu m WHERE m.baja = false ORDER BY m.menuPadre, m.idMenu", Menu.class);
                lstMenu = this.query.getResultList();

            } else {
                // Filtrar menús asociados al Plan de Venta de la suscripción activa
                String jpql = "SELECT DISTINCT m FROM Menu m JOIN m.planVentaList p "
                        + "WHERE p.idPlanVenta = :idPlan AND m.baja = false "
                        + "ORDER BY m.menuPadre, m.idMenu";

                this.query = em.createQuery(jpql, Menu.class);
                this.query.setParameter("idPlan", empresa.getSuscripcion().getIdPlanVenta().getIdPlanVenta());
                lstMenu = this.query.getResultList();
            }

            if (!lstMenu.isEmpty()) {
                MenuTree(menuTree, 0, lstMenu);
            }
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, "Error al generar árbol de menús", ee);
        }

        return menuTree;
    }

    private void MenuTree(TreeNode model, Integer idPadre, List<Menu> lstMenu) {
        try {
            List<Menu> lstHijos = new ArrayList<>();
            for (Menu m : lstMenu) {
                Integer padre = (m.getMenuPadre() == null) ? 0 : m.getMenuPadre();
                if (Objects.equals(padre, idPadre)) {
                    lstHijos.add(m);
                }
            }

            if (lstHijos.isEmpty()) return;

            for (Menu hijo : lstHijos) {
                TreeNode subNodo = new CheckboxTreeNode(hijo, model);
                subNodo.setExpanded(true);
                MenuTree(subNodo, hijo.getIdMenu(), lstMenu);
            }
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }
    }
}