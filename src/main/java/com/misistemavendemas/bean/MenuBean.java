package com.misistemavendemas.bean;

import com.google.gson.Gson;
import com.misistemavendemas.clases.FrasesMotivacionales;
import com.misistemavendemas.entities.*;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import jakarta.annotation.PostConstruct;
import jakarta.inject.Named;
import jakarta.faces.context.ExternalContext;
import jakarta.faces.context.FacesContext;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import com.misistemavendemas.entities.Menu;
import com.misistemavendemas.entities.Usuario;
import java.util.Locale;
import java.util.ResourceBundle;
import jakarta.servlet.http.HttpSession;
import com.misistemavendemas.entities.Empresa;
import com.misistemavendemas.entities.Tienda;
import com.misistemavendemas.socket.SocketCliente;
import com.misistemavendemas.task.TaskManager;
import com.misistemavendemas.util.FacesUtil;
import com.misistemavendemas.util.MyUtil;
import com.misistemavendemas.util.PasswordUtil;
import com.misistemavendemas.util.TxUtil;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Calendar;
import jakarta.annotation.Resource;
import jakarta.enterprise.context.SessionScoped;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.application.ViewHandler;
import jakarta.inject.Inject;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import jakarta.transaction.UserTransaction;
import org.primefaces.PrimeFaces;
import org.primefaces.model.CheckboxTreeNode;
import org.primefaces.model.DefaultTreeNode;
import org.primefaces.model.TreeNode;
import org.primefaces.model.menu.DefaultMenuItem;
import org.primefaces.model.menu.DefaultMenuModel;
import org.primefaces.model.menu.DefaultSubMenu;
import org.primefaces.model.menu.MenuModel;

/**
 *
 * @author atahualpa
 */
@SessionScoped
@Named("menuBean")
public class MenuBean implements Serializable {

    @Inject
    private ConfiguracionBean configuracionBean;
    @Inject
    private TransferenciaBean transferenciaBean;
    @Inject
    private PushBean pushBean;
    @PersistenceContext(unitName = "amx-corePU")
    private EntityManager em;
    @Resource
    private UserTransaction uTx;

    private ResourceBundle bundle;
    private Query query = null;
    private MenuModel model;
    private Usuario usuario;
    private Tienda tienda;
    private List<Menu> lstMenu; // Se reemplaza lstMenuPerfil por la lista de entidad Menu
    private List<String> lstImagenes;
    private List<Empresa> lstEmpresas;
    private boolean spanish;
    private boolean configuracionVerificada = false;
    private boolean suscripcionNotificada = false;
    private String oldPassword;
    private String newPassword;
    private String wallpaper;
    private LocalDateTime dateTime;
    private boolean fraseMostrada = false;

    private static final Logger LOG = Logger.getLogger(MenuBean.class.getCanonicalName());

    public boolean isSuscripcionNotificada() {
        return suscripcionNotificada;
    }

    public void setSuscripcionNotificada(boolean suscripcionNotificada) {
        this.suscripcionNotificada = suscripcionNotificada;
    }

    public boolean isFraseMostrada() {
        return fraseMostrada;
    }

    public void setFraseMostrada(boolean fraseMostrada) {
        this.fraseMostrada = fraseMostrada;
    }

    /** Hora de la tienda (se calcula en cada consulta para que el reloj del pie no quede con la hora del inicio de sesión). */
    public LocalDateTime getDateTime() {
        return this.configuracionBean.getConfigurationDateTime();
    }

    public void setDateTime(LocalDateTime dateTime) {
        this.dateTime = dateTime;
    }

    public List<Empresa> getLstEmpresas() {
        return lstEmpresas;
    }

    public void setLstEmpresas(List<Empresa> lstEmpresas) {
        this.lstEmpresas = lstEmpresas;
    }

    public String getWallpaper() {
        return wallpaper;
    }

    public void setWallpaper(String wallpaper) {
        this.wallpaper = wallpaper;
    }

    public List<String> getLstImagenes() {
        return lstImagenes;
    }

    public void setLstImagenes(List<String> lstImagenes) {
        this.lstImagenes = lstImagenes;
    }

    public String getOldPassword() {
        return oldPassword;
    }

    public void setOldPassword(String oldPassword) {
        this.oldPassword = oldPassword;
    }

    public String getNewPassword() {
        return newPassword;
    }

    public void setNewPassword(String newPassword) {
        this.newPassword = newPassword;
    }

    public List<Menu> getLstMenu() {
        return lstMenu;
    }

    public void setLstMenu(List<Menu> lstMenu) {
        this.lstMenu = lstMenu;
    }

    public boolean isSpanish() {
        return spanish;
    }

    public void setSpanish(boolean spanish) {
        this.spanish = spanish;
    }

    public void setBundle(ResourceBundle bundle) {
        this.bundle = bundle;
    }

    public MenuModel getModel() {
        return model;
    }

    public void setModel(MenuModel model) {
        this.model = model;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public void setUsuario(Usuario usuario) {
        this.usuario = usuario;
    }

    public MenuBean() {
    }

    private transient TaskManager taskManager;

    @jakarta.annotation.PreDestroy
    public void detenerTareas() {
        if (this.taskManager != null) {
            this.taskManager.detener();
            this.taskManager = null;
        }
    }

    @PostConstruct
    public void init() {
        FacesContext fc = FacesContext.getCurrentInstance();
        ExternalContext ec = fc.getExternalContext();
        try {
            String idiomaConfigurado = this.configuracionBean.getIdioma();
            if (idiomaConfigurado == null || idiomaConfigurado.isEmpty()) {
                idiomaConfigurado = "es";
                this.configuracionBean.setIdioma(idiomaConfigurado);
            }

            Locale newLocale = new Locale(idiomaConfigurado);
            fc.getViewRoot().setLocale(newLocale);

            this.bundle = ResourceBundle.getBundle("mensaje", newLocale);

            ViewHandler viewHandler = fc.getApplication().getViewHandler();
            if (fc.getViewRoot().getViewId().contains("index.xhtml")) {
                handleIndexPage(fc, ec, viewHandler);
            } else {
                handleNonIndexPage(fc, ec, viewHandler);
            }

            if (!this.configuracionVerificada) {
                verificar_configuracion(fc);
                this.configuracionVerificada = true;
            }

            setWallpaper(ec);
            this.transferenciaBean.verificar_transferencias_recibidas();

            ec.getSession(true);
            ec.getFlash().setKeepMessages(true);
            HttpSession session = (HttpSession) ec.getSession(false);
            Configuracion configuracion = (Configuracion) session.getAttribute("configuracion");
            this.dateTime = this.configuracionBean.getConfigurationDateTime();

        } catch (Exception ee) {
            ViewHandler viewHandler = fc.getApplication().getViewHandler();
            try {
                ec.redirect(viewHandler.getActionURL(fc, "/index.xhtml"));
            } catch (IOException ex) {
                Logger.getLogger(MenuBean.class.getName()).log(Level.SEVERE, null, ex);
            }
            Logger.getLogger(this.getClass().getName()).log(Level.SEVERE, "Error en el método init: ", ee);
        }
    }

    private void redirectToIndex(FacesContext fc, ExternalContext ec, ViewHandler vh) {
        try {
            ec.redirect(vh.getActionURL(fc, "/index.xhtml"));
        } catch (IOException ex) {
            Logger.getLogger(MenuBean.class.getName()).log(Level.SEVERE, null, ex);
        }
    }

    private void handleNonIndexPage(FacesContext fc, ExternalContext ec, ViewHandler vh) {
        ec.getSession(true);
        ec.getFlash().setKeepMessages(true);

        if (!fc.isPostback()) {
            HttpSession session = (HttpSession) ec.getSession(false);
            this.usuario = (Usuario) session.getAttribute("amxUsr");
            this.model = (MenuModel) session.getAttribute("menu");
            this.lstMenu = (List<Menu>) session.getAttribute("listMenu");

            if (this.usuario == null) {
                redirectToIndex(fc, ec, vh);
            } else {
                if (this.model == null) {
                    cargarMenu();
                }
                configuracionBean.cargar_configuracion(this.usuario.getIdEmpresa());
                // Antes se creaba un Timer nuevo (2 tareas cada 10 s, para siempre) en CADA página: ahora uno por sesión
                if (this.taskManager == null) {
                    this.taskManager = new TaskManager(ec, this.usuario.getIdEmpresa(), this.em);
                }
                this.listar_empresas();
            }
        } else {
            verificarSesion();
            this.listar_empresas();
        }
    }

    private void handleIndexPage(FacesContext fc, ExternalContext ec, ViewHandler vh) {
        HttpSession session = (HttpSession) ec.getSession(false);
        this.model = (MenuModel) session.getAttribute("menu");
        this.usuario = (Usuario) session.getAttribute("amxUsr");
        this.lstMenu = (List<Menu>) session.getAttribute("listMenu");

        if (this.usuario == null) {
            redirectToIndex(fc, ec, vh);
        } else {
            if (this.model == null) {
                cargarMenu();
            }
            this.bundle = ResourceBundle.getBundle("mensaje", fc.getViewRoot().getLocale());
        }
    }

    private void setWallpaper(ExternalContext ec) {
        String pathImage = ec.getRequestContextPath().equals("/")
                ? "/faces/jakarta.faces.resource/images/mes/"
                : ec.getRequestContextPath().concat("/faces/jakarta.faces.resource/images/mes/");

        String[] wallpapers = {
            "1.jpg", "2.jpg", "3.jpg", "4.jpg", "5.jpg",
            "6.jpg", "7.jpg", "8.jpg", "9.jpg", "10.jpg",
            "11.jpg", "12.jpg"
        };

        Calendar c = Calendar.getInstance();
        int month = c.get(Calendar.MONTH);
        this.wallpaper = (month >= 0 && month < wallpapers.length)
                ? pathImage.concat(wallpapers[month]) : pathImage.concat("default.png");
    }

    private void verificar_configuracion(FacesContext fc) {
        List<String> mensajes = new ArrayList<>();
        ViewHandler vh = fc.getApplication().getViewHandler();
        Contacto tiene_contacto = null;
        Tienda tiene_tiendas = null;
        Almacen tiene_almacen = null;

        if (this.isTienePermiso("ADM_EMPRESA")) {
            try {
                tiene_contacto = this.em.createQuery("SELECT c FROM Contacto c WHERE c.idEmpresa = :idEmpresa", Contacto.class)
                        .setParameter("idEmpresa", this.usuario.getIdEmpresa())
                        .setMaxResults(1)
                        .getSingleResult();
            } catch (Exception e) {
                mensajes.add(this.bundle.getString("sin_contacto") + "<br/><a href='" + vh.getActionURL(fc, "/administracion/empresa.xhtml") + "'>" + this.bundle.getString("configurar") + "</a>");
            }

            try {
                tiene_tiendas = this.em.createQuery("SELECT t FROM Tienda t WHERE t.idEmpresa = :idEmpresa", Tienda.class)
                        .setParameter("idEmpresa", this.usuario.getIdEmpresa())
                        .setMaxResults(1)
                        .getSingleResult();
                try {
                    this.em.createQuery("SELECT c FROM Caja c WHERE c.idTienda = :idTienda "
                            + "AND c.idTipoCaja.idTipoCaja = 1 AND c.baja = false", Caja.class)
                            .setParameter("idTienda", tiene_tiendas)
                            .setMaxResults(1)
                            .getSingleResult();
                } catch (Exception e) {
                    mensajes.add(this.bundle.getString("sin_caja")
                            + "<br/><a href='" + vh.getActionURL(fc, "/catalogos/tienda.xhtml") + "'>" + this.bundle.getString("configurar") + "</a>");
                }

                if (!mensajes.isEmpty()) {
                    try {
                        tiene_almacen = this.em.createQuery("SELECT a FROM Almacen a WHERE a.idTienda = :idTienda", Almacen.class)
                                .setParameter("idTienda", tiene_tiendas)
                                .setMaxResults(1)
                                .getSingleResult();
                    } catch (Exception e) {
                        mensajes.add(this.bundle.getString("sin_almacen") + "<br/><a href='" + vh.getActionURL(fc, "/catalogos/almacen.xhtml") + "'>" + this.bundle.getString("configurar") + "</a>");
                    }
                }
            } catch (Exception e) {
                mensajes.add(this.bundle.getString("sin_tienda") + "<br/><a href='" + vh.getActionURL(fc, "/catalogos/tienda.xhtml") + "'>" + this.bundle.getString("configurar") + "</a>");
            }

            if (!mensajes.isEmpty()) {
                for (String mensaje : mensajes) {
                    fc.addMessage(null, new FacesMessage(FacesMessage.SEVERITY_ERROR, this.bundle.getString("conf_incompleta"), mensaje));
                }
            }
        }
    }

    private void listar_empresas() {
        if (this.usuario != null && Boolean.TRUE.equals(this.usuario.getSuper1())) {
            this.lstEmpresas = this.em.createQuery("SELECT e FROM Empresa e WHERE e.baja = false "
                    + "ORDER BY e.razonSocial", Empresa.class).getResultList();
        }
    }

    private void verificarSesion() {
        FacesContext fc = FacesContext.getCurrentInstance();
        ExternalContext ec = fc.getExternalContext();
        try {
            ec.getSession(true);
            ec.getFlash().setKeepMessages(true);
            HttpSession session = (HttpSession) ec.getSession(false);
            this.usuario = (Usuario) session.getAttribute("amxUsr");
            this.model = (MenuModel) session.getAttribute("menu");
            this.lstMenu = (List<Menu>) session.getAttribute("listMenu");
            if (this.usuario == null) {
                ec.redirect("index.xhtml");
            } else {
                if (this.model == null) {
                    cargarMenu();
                }
            }
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }
    }

    public void cargarMenu() {
        FacesContext fc = FacesContext.getCurrentInstance();
        ExternalContext ec = fc.getExternalContext();
        try {
            if (this.usuario != null && this.usuario.getIdUsuario() != null) {
                if (this.usuario.getIdPerfil() != null) {
                    if (this.model == null) {
                        generarMenu(this.usuario.getIdPerfil().getIdPerfil());
                        HttpSession session = (HttpSession) ec.getSession(false);
                        session.setAttribute("menu", this.model);
                        session.setAttribute("listMenu", this.lstMenu);
                    }
                }
            }
        } catch (Exception e) {
            LOG.log(Level.SEVERE, null, e);
        }
    }

    private void generarMenu(int idRol) {
        String jpql = "SELECT m FROM Menu m JOIN m.perfilList p "
                + "WHERE p.idPerfil = :idPerfil AND m.baja = false "
                + "ORDER BY m.idMenu, m.menuPadre";

        TypedQuery<Menu> qery = this.em.createQuery(jpql, Menu.class);
        qery.setParameter("idPerfil", idRol); // o el ID correspondiente
        this.lstMenu = qery.getResultList();

        if (!this.lstMenu.isEmpty()) {
            this.model = new DefaultMenuModel();
            DefaultMenuItem item = new DefaultMenuItem();
            item.setValue("Home");
            item.setCommand("INICIO");
            item.setIcon("pi pi-home");
            item.setImmediate(true);
            this.model.getElements().add(item);
            Menu(this.model, 0, this.lstMenu);
        }
    }

    private void Menu(MenuModel model, Integer idPadre, List<Menu> lstMenu) {
        try {
            DefaultSubMenu subMenu;
            List<Menu> lstHijos = new ArrayList<>();
            String idiomaActual = this.configuracionBean.getIdioma();
            for (Menu m : lstMenu) {
                if (m.getMenuPadre().equals(idPadre)) {
                    lstHijos.add(m);
                }
            }
            if (lstHijos.isEmpty()) {
                return;
            }

            for (Menu hijo : lstHijos) {
                String label;
                if (idiomaActual == null) {
                    label = hijo.getDescripcion();
                } else {
                    switch (idiomaActual) {
                        case "en":
                            label = hijo.getDescripcionEn();
                            break;
                        case "fr":
                            label = hijo.getDescripcionFr();
                            break;
                        default:
                            label = hijo.getDescripcion();
                            break;
                    }
                }

                if ("#".equals(hijo.getUrl())) {
                    subMenu = new DefaultSubMenu();
                    subMenu.setId(String.valueOf(hijo.getIdMenu()));
                    subMenu.setLabel(label);
                    subMenu.setIcon(hijo.getIcono());
                    Menu(subMenu, hijo.getIdMenu(), lstMenu);
                    model.getElements().add(subMenu);
                } else {
                    DefaultMenuItem item = new DefaultMenuItem();
                    item.setId(String.valueOf(hijo.getIdMenu()));
                    item.setValue(label);
                    item.setCommand(hijo.getUrl());
                    item.setAjax(false);
                    item.setImmediate(true);
                    item.setIcon(hijo.getIcono());
                    model.getElements().add(item);
                    Menu(model, hijo.getIdMenu(), lstMenu);
                }
            }
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }
    }

    private void Menu(DefaultSubMenu subMenu, Integer idPadre, List<Menu> lstMenu) {
        try {
            List<Menu> lstHijos = new ArrayList<>();
            String idiomaActual = this.configuracionBean.getIdioma();

            for (Menu m : lstMenu) {
                if (m.getMenuPadre().equals(idPadre)) {
                    lstHijos.add(m);
                }
            }

            if (lstHijos.isEmpty()) {
                return;
            }

            for (Menu hijo : lstHijos) {
                String label;
                if ("en".equals(idiomaActual)) {
                    label = hijo.getDescripcionEn();
                } else if ("fr".equals(idiomaActual)) {
                    label = hijo.getDescripcionFr();
                } else {
                    label = hijo.getDescripcion();
                }
                if ("#".equals(hijo.getUrl())) {
                    DefaultSubMenu subMen = new DefaultSubMenu();
                    subMen.setId(String.valueOf(hijo.getIdMenu()));
                    subMen.setLabel(label);
                    subMenu.getElements().add(subMen);
                    subMenu.setIcon(hijo.getIcono());
                    Menu(subMen, hijo.getIdMenu(), lstMenu);
                } else {
                    DefaultMenuItem item = new DefaultMenuItem();
                    item.setId(String.valueOf(hijo.getIdMenu()));
                    item.setValue(label);
                    item.setCommand(hijo.getUrl());
                    item.setAjax(false);
                    item.setImmediate(true);
                    item.setIcon(hijo.getIcono());
                    subMenu.getElements().add(item);
                    Menu(subMenu, hijo.getIdMenu(), lstMenu);
                }
            }
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }
    }

    public TreeNode generarMenuTree() {
        TreeNode menuTree = new CheckboxTreeNode();
        this.query = em.createNamedQuery("Menu.findAll", Menu.class);
        List<Menu> lstMenuAll = this.query.getResultList();
        if (!lstMenuAll.isEmpty()) {
            MenuTree(menuTree, 0, lstMenuAll);
        }

        return menuTree;
    }

    private void MenuTree(TreeNode model, Integer idPadre, List<Menu> lstMenu) {
        try {
            TreeNode subMenu;
            List<Menu> lstHijos = new ArrayList<>();
            for (Menu m : lstMenu) {
                if (m.getMenuPadre().equals(idPadre)) {
                    lstHijos.add(m);
                }
            }

            if (lstHijos.isEmpty()) {
                return;
            }

            for (Menu hijo : lstHijos) {
                if ("#".equals(hijo.getUrl())) {
                    subMenu = new DefaultTreeNode(hijo, model);
                    MenuTree(subMenu, hijo.getIdMenu(), lstMenu);
                } else {
                    DefaultTreeNode item = new DefaultTreeNode(hijo, model);
                    MenuTree(item, hijo.getIdMenu(), lstMenu);
                }
            }
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }
    }

    public void logout() throws IOException {
        this.usuario = null;
        FacesContext fc = FacesContext.getCurrentInstance();
        ExternalContext ec = fc.getExternalContext();
        ViewHandler vh = fc.getApplication().getViewHandler();
        try {
            if (this.em != null && this.em.isOpen()) {
                this.em.getEntityManagerFactory().getCache().evictAll();
            }

            HttpSession session = (HttpSession) ec.getSession(false);
            if (session != null) {
                session.invalidate();
            }

            ec.redirect(vh.getActionURL(fc, "/index.xhtml"));

        } catch (IllegalStateException | IOException e) {
            ec.redirect(vh.getActionURL(fc, "/index.xhtml"));
        }
    }

    public void cambiar_password() {
        try {
            this.newPassword = "";
            this.oldPassword = "";
            PrimeFaces.current().executeScript("PF('poppassword').show();");
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void guardar_password() {
        try {
            if (this.newPassword == null || this.newPassword.length() < 8) {
                FacesUtil.addErrorMessage(null, "Password", "La nueva contraseña debe tener al menos 8 caracteres");
                return;
            }
            
            if (isPasswordValido()) {
                uTx.begin();
                this.usuario.setPassword(PasswordUtil.hash(this.newPassword));
                this.em.merge(this.usuario);
                this.em.flush();
                uTx.commit();
                PrimeFaces.current().executeScript("PF('poppassword').hide();");
                FacesUtil.addSuccessMessage(null, "Password", bundle.getString("password_cambiado"));
            } else {
                FacesUtil.addErrorMessage(null, "Password", bundle.getString("password_error"));
            }
        } catch (Exception ee) {
            TxUtil.rollback(uTx);
            LOG.log(Level.SEVERE, ee.getMessage(), ee);
        }
    }

    public boolean isPasswordValido() {
        try {
            Usuario actual = this.em.createQuery("SELECT u FROM Usuario u WHERE u.baja = false "
                    + "AND u.idUsuario = :idUsuario", Usuario.class)
                    .setParameter("idUsuario", this.usuario.getIdUsuario())
                    .getResultList().stream().findFirst().orElse(null);
            return actual != null && PasswordUtil.verificar(this.oldPassword, actual.getPassword());
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
            return false;
        }
    }

    public boolean isTienePermiso(String navegacion) {
        try {
            if (this.lstMenu == null) {
                return false;
            }
            return this.lstMenu.stream()
                    .anyMatch(m -> m.getUrl() != null && m.getUrl().equals(navegacion));
        } catch (Exception ee) {
            return false;
        }
    }

    public String mostrar_tienda(Empleado empleado) {
        if (this.tienda == null) {
            try {
                this.query = this.em.createQuery("SELECT t FROM EmpleadoTienda t WHERE t.idEmpleado = :empleado "
                        + "AND t.baja = false", EmpleadoTienda.class);
                this.query.setParameter("empleado", empleado);
                EmpleadoTienda ti = (EmpleadoTienda) this.query.setMaxResults(1).getSingleResult();
                this.pushBean.setTienda(ti.getIdTienda());
                this.tienda = ti.getIdTienda();
                return tienda.getNombre().toUpperCase();
            } catch (Exception ee) {
                LOG.log(Level.SEVERE, ee.getMessage());
                return "";
            }
        } else {
            return this.tienda.getNombre().toUpperCase();
        }
    }

    public void cambiar_empresa() {
        FacesContext fc = FacesContext.getCurrentInstance();
        ExternalContext ec = fc.getExternalContext();
        try {
            HttpSession session = (HttpSession) ec.getSession(false);
            session.removeAttribute("amxUsr");
            session.setAttribute("amxUsr", this.usuario);
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    private void iniciar_socket_cliente() {
        try {
            SocketCliente sc = new SocketCliente();
            sc.startClient();
        } catch (Exception ex) {
            Logger.getLogger(MenuBean.class.getName()).log(Level.SEVERE, null, ex);
        }
    }

    /**
     * FRASE MOTIVACIONAL *
     */
    public void mostrarFraseMotivacional() {
        if (!FacesContext.getCurrentInstance().isPostback() && !this.fraseMostrada) {
            if (this.usuario != null) {
                try {
                    FrasesMotivacionales fraseObj = obtenerFraseDesdeAPI();

                    if (fraseObj != null && fraseObj.getText() != null && !fraseObj.getText().isEmpty()) {
                        String nombreUsuario = this.usuario.getIdEmpleado().getIdPersona().getNombre();
                        String saludo = "Te doy la bienvenida, " + com.misistemavendemas.util.HtmlUtil.escapeHtml(nombreUsuario);

                        String textoFrase = com.misistemavendemas.util.HtmlUtil.escapeHtml(fraseObj.getText().replace("\n", " "));

                        String autor = (fraseObj.getAuthor_id() != null && !fraseObj.getAuthor_id().trim().isEmpty())
                                ? com.misistemavendemas.util.HtmlUtil.escapeHtml(fraseObj.getAuthor_id())
                                : "Anónimo";

                        String htmlContent = String.format(
                                "<div style=\"font-family: inherit; text-align: center; padding: 5px 10px;\">"
                                + "  <p style=\"font-size: 1.1em; font-weight: 600; color: #4A5568; margin-bottom: 15px;\">%s</p>"
                                + "  <blockquote style=\"font-size: 1.15em; font-style: italic; color: #2D3748; margin: 0 0 12px 0; line-height: 1.5;\">“%s”</blockquote>"
                                + "  <p style=\"font-size: 0.95em; font-weight: bold; color: #718096; margin: 0;\">— %s</p>"
                                + "</div>",
                                saludo, textoFrase, autor
                        );

                        String scriptSwal = String.format(
                                "Swal.fire({"
                                + "  title: '¡Frase del día!',"
                                + "  html: '%s',"
                                + "  icon: 'info',"
                                + "  timer: 5000,"
                                + "  timerProgressBar: true,"
                                + "  confirmButtonText: 'Cerrar ventana',"
                                + "  confirmButtonColor: '#2563EB',"
                                + "  didOpen: function(toast) {"
                                + "    toast.style.borderLeft = '6px solid #38bdf8';"
                                + "    toast.style.boxShadow = '0 10px 25px rgba(0,0,0,0.5)';"
                                + "    toast.style.borderRadius = '10px';"
                                + "    toast.style.padding = '16px 20px';"
                                + "    var progressBar = toast.querySelector('.swal2-timer-progress-bar');"
                                + "    if (progressBar) {"
                                + "      progressBar.style.backgroundColor = '#38bdf8';"
                                + "    }"
                                + "  }"
                                + "});",
                                com.misistemavendemas.util.HtmlUtil.escapeJs(htmlContent)
                        );

                        PrimeFaces.current().executeScript(scriptSwal);
                        this.fraseMostrada = true;
                    }
                } catch (Exception e) {
                    LOG.log(Level.SEVERE, "Error al obtener la frase motivacional", e);
                }
            } else {
                try {
                    this.logout();
                } catch (IOException ex) {
                    Logger.getLogger(MenuBean.class.getName()).log(Level.SEVERE, null, ex);
                }
            }

        }
    }

    private FrasesMotivacionales obtenerFraseDesdeAPI() {
        HttpURLConnection conn = null;
        try {
            URL url = new URL("https://www.positive-api.online/phrase/esp");
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setRequestProperty("Accept", "application/json");
            conn.setConnectTimeout(3000);
            conn.setReadTimeout(3000);

            if (conn.getResponseCode() == 200) {
                try (BufferedReader br = new BufferedReader(
                        new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                    StringBuilder sb = new StringBuilder();
                    String line;
                    while ((line = br.readLine()) != null) {
                        sb.append(line);
                    }

                    Gson gson = new Gson();
                    return gson.fromJson(sb.toString(), FrasesMotivacionales.class);
                }
            }
        } catch (Exception e) {
            LOG.log(Level.WARNING, "No se pudo consultar la API de frases motivacionales: {0}", e.getMessage());
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
        return null;
    }

    /**
     * Verifica los días restantes de la suscripción de la empresa. Muestra una
     * alerta con SweetAlert si faltan 15 días o menos para el vencimiento.
     */
    // ---- Aviso persistente de suscripción (banner en la plantilla), calculado como máximo cada 5 minutos
    private String avisoSuscripcion;
    private String avisoSuscripcionNivel;
    private long avisoSuscripcionTs;

    private void calcularAvisoSuscripcion() {
        long ahora = System.currentTimeMillis();
        if (ahora - avisoSuscripcionTs < 300_000L) {
            return;
        }
        avisoSuscripcionTs = ahora;
        avisoSuscripcion = null;
        avisoSuscripcionNivel = null;
        try {
            if (this.usuario == null || Boolean.TRUE.equals(this.usuario.getSuper1()) || this.usuario.getIdEmpresa() == null) {
                return;
            }
            List<EmpresaSuscripcion> l = this.em.createQuery(
                    "SELECT s FROM EmpresaSuscripcion s WHERE s.idEmpresa = :e ORDER BY s.idSuscripcion DESC", EmpresaSuscripcion.class)
                    .setParameter("e", this.usuario.getIdEmpresa()).setMaxResults(1).getResultList();
            com.misistemavendemas.services.SuscripcionService.Aviso a =
                    com.misistemavendemas.services.SuscripcionService.aviso(l.isEmpty() ? null : l.get(0));
            if (a != null) {
                avisoSuscripcion = a.getMensaje();
                avisoSuscripcionNivel = a.getNivel();
            }
        } catch (Exception e) {
            LOG.log(Level.WARNING, "No se pudo calcular el aviso de suscripción", e);
        }
    }

    public String getAvisoSuscripcion() {
        calcularAvisoSuscripcion();
        return avisoSuscripcion;
    }

    /** Colores del banner según el nivel. */
    public String getEstiloAvisoSuscripcion() {
        calcularAvisoSuscripcion();
        String fondo = "danger".equals(avisoSuscripcionNivel) ? "#fee2e2;color:#991b1b;border-color:#fca5a5"
                : "warning".equals(avisoSuscripcionNivel) ? "#fef3c7;color:#92400e;border-color:#fcd34d"
                : "#dbeafe;color:#1e40af;border-color:#93c5fd";
        return "padding:8px 14px;margin:0 0 8px 0;border:1px solid;border-radius:6px;font-weight:600;background:" + fondo;
    }

    public void verificarVencimientoSuscripcion() {
        if (this.suscripcionNotificada || this.usuario == null || Boolean.TRUE.equals(this.usuario.getSuper1())) {
            return; // Omitir si ya se notificó en esta sesión o si es superusuario
        }

        try {
            Empresa empresa = this.usuario.getIdEmpresa();
            if (empresa == null) {
                return;
            }

            // Misma regla que el login: la suscripción vigente es la más reciente (sin filtrar por estatus)
            TypedQuery<EmpresaSuscripcion> query = this.em.createQuery(
                    "SELECT s FROM EmpresaSuscripcion s WHERE s.idEmpresa = :idEmpresa ORDER BY s.idSuscripcion DESC",
                    EmpresaSuscripcion.class)
                    .setParameter("idEmpresa", empresa)
                    .setMaxResults(1);

            List<EmpresaSuscripcion> lstSuscripcion = query.getResultList();

            if (!lstSuscripcion.isEmpty()) {
                EmpresaSuscripcion suscripcion = lstSuscripcion.get(0);
                java.util.Date fechaVencimiento = suscripcion.getFechaVencimiento();

                if (fechaVencimiento != null) {
                    java.util.Date hoy = new java.util.Date();
                    long diferenciaMillis = fechaVencimiento.getTime() - hoy.getTime();
                    long diasRestantes = com.misistemavendemas.services.SuscripcionService.diasRestantes(suscripcion);

                    // Si la fecha cae el mismo día o en el futuro cercano (<= 15 días)
                    int gracia = com.misistemavendemas.services.SuscripcionService.diasGracia();
                    if (diasRestantes >= -gracia && diasRestantes <= 15) {
                        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("dd/MM/yyyy");
                        String fechaFormateada = sdf.format(fechaVencimiento);

                        String titulo = diasRestantes < 0 ? "¡Su suscripción venció!" : diasRestantes == 0 ? "¡Su suscripción vence hoy!" : "¡Atención: Suscripción por vencer!";
                        String mensaje = diasRestantes < 0
                                ? "Su plan venció el " + fechaFormateada + " y está en periodo de gracia (" + (gracia + diasRestantes) + " día(s) restantes). Renueve para evitar el bloqueo del acceso."
                                : diasRestantes == 0
                                ? "Su plan vence el día de hoy (" + fechaFormateada + "). Por favor, renueve su suscripción para evitar interrupciones en el servicio."
                                : "Le quedan <b>" + diasRestantes + " día(s)</b> de suscripción (Vence el: " + fechaFormateada + "). Por favor realice su pago a tiempo para evitar la suspensión del servicio.";

                        String icon = diasRestantes <= 3 ? "warning" : "info";

                        String scriptSwal = String.format(
                                "Swal.fire({"
                                + "  title: '%s',"
                                + "  html: '%s',"
                                + "  icon: '%s',"
                                + "  confirmButtonText: 'Entendido',"
                                + "  confirmButtonColor: '#f59e0b'"
                                + "});",
                                titulo, mensaje, icon
                        );

                        PrimeFaces.current().executeScript(scriptSwal);
                        this.suscripcionNotificada = true;
                    }
                }
            }
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error al verificar el vencimiento de la suscripción", e);
        }
    }
}
