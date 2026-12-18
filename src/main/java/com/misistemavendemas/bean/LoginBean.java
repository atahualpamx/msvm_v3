package com.misistemavendemas.bean;

import com.misistemavendemas.entities.Configuracion;
import com.misistemavendemas.entities.Empresa;
import com.misistemavendemas.entities.EmpresaSuscripcion;
import com.misistemavendemas.entities.Usuario;
import com.misistemavendemas.util.MyUtil;
import com.misistemavendemas.util.PasswordUtil;
import com.misistemavendemas.util.TxUtil;
import java.io.IOException;
import jakarta.inject.Named;
import jakarta.faces.view.ViewScoped;
import java.io.Serializable;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.ResourceBundle;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import jakarta.faces.context.ExternalContext;
import jakarta.faces.context.FacesContext;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.transaction.UserTransaction;
import org.primefaces.PrimeFaces; // Importante para ejecutar SweetAlert2

/**
 *
 * @author Atahualpa
 */
@Named(value = "loginBean")
@ViewScoped
public class LoginBean implements Serializable {

    private ResourceBundle bundle;
    private static final Logger LOG = Logger.getLogger(LoginBean.class.getCanonicalName());
    private static final String COOKIE_USUARIO = "btuser";
    private static final String[] COOKIES_OBSOLETAS = {"btpasswd", "btremember"};
    @PersistenceContext(unitName = "amx-corePU")
    private EntityManager em;
    @Resource
    private UserTransaction uTx;
    private String login;
    private String password;
    private String remember1 = "";
    private boolean remember;
    private String idEmpresa;
    private Usuario usuario;
    private static final int MAX_INTENTOS = 3;
    private static final long BLOQUEO_MS = 15 * 60 * 1000L;
    private static final Map<String, Intentos> INTENTOS_FALLIDOS = new ConcurrentHashMap<>();

    public String getRemember1() {
        return remember1;
    }

    public void setRemember1(String remember1) {
        this.remember1 = remember1;
    }

    public boolean isRemember() {
        return remember;
    }

    public void setRemember(boolean remember) {
        this.remember = remember;
    }

    public String getIdEmpresa() {
        return idEmpresa;
    }

    public void setIdEmpresa(String idEmpresa) {
        this.idEmpresa = idEmpresa;
    }

    public void setBundle(ResourceBundle bundle) {
        this.bundle = bundle;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public void setUsuario(Usuario usuario) {
        this.usuario = usuario;
    }

    public String getLogin() {
        return login;
    }

    public void setLogin(String login) {
        this.login = login;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public LoginBean() {
        this.usuario = new Usuario();
    }

    @PostConstruct
    public void init() {
        FacesContext fc = FacesContext.getCurrentInstance();
        ExternalContext ec = fc.getExternalContext();
        ec.getFlash().setKeepMessages(true);
        leerCookieUsuario(ec);

        HttpSession session = (HttpSession) ec.getSession(false);
        this.usuario = (HttpSession) session != null ? (Usuario) session.getAttribute("amxUsr") : null;
        if (this.usuario != null) {
            try {
                ec.redirect("faces/welcome.xhtml");
            } catch (IOException ex) {
                Logger.getLogger(LoginBean.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }

    public String iniciarSesion() {
        FacesContext fc = FacesContext.getCurrentInstance();
        Locale locale = fc.getViewRoot().getLocale();
        ExternalContext ec = fc.getExternalContext();
        String nombre = this.login == null ? "" : this.login.trim();
        String clave = this.password;
        this.password = null;
        this.bundle = ResourceBundle.getBundle("mensaje", locale);

        try {
            if (estaBloqueado(nombre)) {
                Intentos i = INTENTOS_FALLIDOS.get(nombre.toLowerCase());
                long restanteMs = (i != null) ? BLOQUEO_MS - (System.currentTimeMillis() - i.ultimo) : 0;
                long minutosRestantes = (long) Math.ceil(restanteMs / 60000.0);

                String etiqueta = (minutosRestantes == 1) ? "1 minuto" : Math.max(1, minutosRestantes) + " minutos";
                
                mostrarAlertaSweet("Demasiados intentos", "Demasiados intentos fallidos. Intente de nuevo en " + etiqueta + ".", "warning");
                return "";
            }

            boolean esSuperUser = "999".equals(this.idEmpresa);

            if (esSuperUser) {
                this.usuario = this.em.createQuery(
                        "SELECT u FROM Usuario u WHERE u.nombreUsuario = :login "
                        + "AND u.baja = false AND u.super1 = true",
                        Usuario.class)
                        .setParameter("login", nombre)
                        .setMaxResults(1)
                        .getResultList().stream().findFirst().orElse(null);
            } else {
                this.usuario = this.em.createQuery(
                        "SELECT u FROM Usuario u WHERE u.nombreUsuario = :login "
                        + "AND u.idEmpresa.idEmpresa = :idEmpresa "
                        + "AND u.baja = false",
                        Usuario.class)
                        .setParameter("login", nombre)
                        .setParameter("idEmpresa", Integer.valueOf(this.idEmpresa))
                        .setMaxResults(1)
                        .getResultList().stream().findFirst().orElse(null);
            }

            if (this.usuario == null || !PasswordUtil.verificar(clave, usuario.getPassword())) {
                registrarFallo(nombre);
                limpiarCamposSensibles();
                LOG.log(Level.WARNING, "Intento de acceso fallido para el usuario {0} desde {1}",
                        new Object[]{nombre, MyUtil.getRemoteAddr(ec)});
                
                mostrarAlertaSweet("Error de autenticación", bundle.getString("usr_pass_err"), "error");
                return "";
            }
            
            INTENTOS_FALLIDOS.remove(nombre.toLowerCase());
            
            if (!PasswordUtil.esHashBCrypt(usuario.getPassword())) {
                migrarHash(usuario, clave);
            }
            
            /* VALIDACIÓN Y CARGA DE SUSCRIPCIÓN Y PLAN */
            if (!esSuperUser) { 
                Empresa empresa = this.usuario.getIdEmpresa();

                TypedQuery<EmpresaSuscripcion> suscrQuery
                        = this.em.createQuery("SELECT s FROM EmpresaSuscripcion s WHERE s.idEmpresa = :idEmpresa ORDER BY s.idSuscripcion DESC", EmpresaSuscripcion.class)
                                .setParameter("idEmpresa", empresa);

                List<EmpresaSuscripcion> lstSuscripciones = suscrQuery.getResultList();

                if (lstSuscripciones.isEmpty()) {
                    limpiarCamposSensibles();
                    mostrarAlertaSweet("Suscripción no encontrada", "La empresa no cuenta con una suscripción o plan asignado.", "warning");
                    return "";
                }

                EmpresaSuscripcion susActiva = lstSuscripciones.get(0);
                if (!com.misistemavendemas.services.SuscripcionService.permiteAcceso(susActiva)) {
                    limpiarCamposSensibles();
                    boolean inactiva = !com.misistemavendemas.services.SuscripcionService.esActiva(susActiva);
                    if (inactiva) {
                        mostrarAlertaSweet("Suscripción no activa", "La suscripción de la empresa está suspendida o cancelada. Contacte a soporte.", "warning");
                    } else {
                        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("dd/MM/yyyy");
                        mostrarAlertaSweet("Suscripción vencida", "El plan de suscripción venció el " + sdf.format(susActiva.getFechaVencimiento()) + ". Por favor renueve su servicio.", "warning");
                    }
                    return "";
                }

                empresa.setSuscripcion(susActiva);
                this.usuario.setIdEmpresa(empresa);
            }

            HttpServletRequest request = (HttpServletRequest) ec.getRequest();
            HttpSession anterior = request.getSession(false);
            if (anterior != null) {
                anterior.invalidate();
            }
            HttpSession session = request.getSession(true);
            session.setAttribute("amxUsr", this.usuario);

            TypedQuery<Configuracion> queryConfig = this.em.createQuery(
                    "SELECT c FROM Configuracion c WHERE c.idEmpresa = :idEmpresa",
                    Configuracion.class
            );
            queryConfig.setParameter("idEmpresa", this.usuario.getIdEmpresa());

            List<Configuracion> configs = queryConfig.getResultList();
            if (!configs.isEmpty()) {
                session.setAttribute("configuracion", configs.get(0));
            }

            guardarCookies((HttpServletResponse) ec.getResponse(), request);

            LOG.log(Level.INFO, "{0} inició sesión exitosamente", this.usuario.getNombreUsuario());
            limpiarCamposSensibles();

            return "welcome.xhtml?faces-redirect=true";

        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error durante el proceso de autenticación", e);
            limpiarCamposSensibles();
            mostrarAlertaSweet("Error del sistema", bundle.getString("usr_pass_err"), "error");
            return "";
        }
    }

    public String iniciarSesionAdmin() {
        FacesContext fc = FacesContext.getCurrentInstance();
        Locale locale = fc.getViewRoot().getLocale();
        this.bundle = ResourceBundle.getBundle("mensaje", locale);
        ExternalContext ec = fc.getExternalContext();
        String nombre = this.login == null ? "" : this.login.trim();
        // Clave de bloqueo propia del acceso de administración (no se mezcla con el login normal)
        String claveBloqueo = "admin:" + nombre;

        try {
            String clave = this.password;
            this.password = null;

            if (estaBloqueado(claveBloqueo)) {
                limpiarCamposSensibles();
                mostrarAlertaSweet("Demasiados intentos", "Demasiados intentos fallidos. Intente de nuevo más tarde.", "warning");
                return "";
            }

            this.usuario = this.em.createQuery(
                    "SELECT u FROM Usuario u WHERE u.nombreUsuario = :login "
                    + "AND u.baja = false AND u.super1 = true",
                    Usuario.class)
                    .setParameter("login", nombre)
                    .setMaxResults(1)
                    .getResultList().stream().findFirst().orElse(null);

            if (this.usuario == null || !PasswordUtil.verificar(clave, usuario.getPassword())) {
                registrarFallo(claveBloqueo);
                limpiarCamposSensibles();
                LOG.log(Level.WARNING, "Intento de acceso de administración fallido para {0} desde {1}",
                        new Object[]{nombre, MyUtil.getRemoteAddr(ec)});
                mostrarAlertaSweet("Error de autenticación", bundle.getString("usr_pass_err"), "error");
                return "";
            }

            INTENTOS_FALLIDOS.remove(claveBloqueo.toLowerCase());

            if (!PasswordUtil.esHashBCrypt(usuario.getPassword())) {
                migrarHash(usuario, clave);
            }

            // Nueva sesión tras autenticar (evita la fijación de sesión)
            HttpServletRequest request = (HttpServletRequest) ec.getRequest();
            HttpSession anterior = request.getSession(false);
            if (anterior != null) {
                anterior.invalidate();
            }
            HttpSession session = request.getSession(true);
            session.setAttribute("amxUsr", this.usuario);
            LOG.log(Level.INFO, "{0} inició sesión de administración desde {1}",
                    new Object[]{this.usuario.getNombreUsuario(), MyUtil.getRemoteAddr(ec)});
            limpiarCamposSensibles();

            return "plan_venta.xhtml?faces-redirect=true";

        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error durante el proceso de autenticación", e);
            limpiarCamposSensibles();
            mostrarAlertaSweet("Error del sistema", bundle.getString("usr_pass_err"), "error");
            return "";
        }
    }

    /**
     * Método auxiliar para disparar SweetAlert2 desde el backend hacia el cliente
     */
    private void mostrarAlertaSweet(String titulo, String mensaje, String tipo) {
        String script = String.format("Swal.fire({title: '%s', text: '%s', icon: '%s', confirmButtonText: 'Aceptar'});",
                titulo.replace("'", "\\'"), 
                mensaje.replace("'", "\\'"), 
                tipo);
        PrimeFaces.current().executeScript(script);
    }

    private void limpiarCamposSensibles() {
        this.password = "";
    }

    private void migrarHash(Usuario usuario, String clave) {
        try {
            uTx.begin();
            usuario.setPassword(PasswordUtil.hash(clave));
            usuario = em.merge(usuario);
            em.flush();
            uTx.commit();
        } catch (Exception ex) {
            TxUtil.rollback(uTx);
            LOG.log(Level.WARNING, "No se pudo migrar la contraseña del usuario a BCrypt", ex);
        }
    }
     
    private void guardarCookies(HttpServletResponse response, HttpServletRequest request) {
        for (String obsoleta : COOKIES_OBSOLETAS) {
            removeCookie(response, obsoleta);
        }
        if (remember) {
            Cookie cookie = new Cookie(COOKIE_USUARIO, this.idEmpresa.trim());
            cookie.setMaxAge(60 * 60 * 24 * 30);
            cookie.setHttpOnly(true);
            cookie.setSecure(request.isSecure());
            cookie.setPath(request.getContextPath().isEmpty() ? "/" : request.getContextPath());
            response.addCookie(cookie);
        } else {
            removeCookie(response, COOKIE_USUARIO);
        }
    }

    private void leerCookieUsuario(ExternalContext ec) {
        Cookie[] cookies = ((HttpServletRequest) ec.getRequest()).getCookies();
        if (cookies == null) {
            return;
        }
        for (Cookie cookie : cookies) {
            if (COOKIE_USUARIO.equals(cookie.getName()) && !cookie.getValue().isEmpty()) {
                this.idEmpresa = cookie.getValue();
                this.remember = true;
            }
        }
    }

    public void removeCookie(HttpServletResponse response, String name) {
        FacesContext fc = FacesContext.getCurrentInstance();
        String path = fc == null ? "/" : fc.getExternalContext().getRequestContextPath();
        for (String p : new String[]{path.isEmpty() ? "/" : path, path + "/", path + "/faces"}) {
            Cookie cookie = new Cookie(name, "");
            cookie.setMaxAge(0);
            cookie.setPath(p);
            response.addCookie(cookie);
        }
    }
    
    private static boolean estaBloqueado(String nombre) {
        Intentos i = INTENTOS_FALLIDOS.get(nombre.toLowerCase());
        if (i == null) {
            return false;
        }
        if (System.currentTimeMillis() - i.ultimo > BLOQUEO_MS) {
            INTENTOS_FALLIDOS.remove(nombre.toLowerCase());
            return false;
        }
        return i.total >= MAX_INTENTOS;
    }

    private static void registrarFallo(String nombre) {
        INTENTOS_FALLIDOS.compute(nombre.toLowerCase(), (k, i) -> {
            long ahora = System.currentTimeMillis();
            if (i == null || ahora - i.ultimo > BLOQUEO_MS) {
                return new Intentos(1, ahora);
            }
            return new Intentos(i.total + 1, ahora);
        });
    }

    private static final class Intentos {
        final int total;
        final long ultimo;

        Intentos(int total, long ultimo) {
            this.total = total;
            this.ultimo = ultimo;
        }
    }
}