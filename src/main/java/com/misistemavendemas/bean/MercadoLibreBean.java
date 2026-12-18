package com.misistemavendemas.bean;

import com.misistemavendemas.entities.Empresa;
import com.misistemavendemas.entities.Usuario;
import com.misistemavendemas.mercadolibre.MlService;
import java.io.Serializable;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import jakarta.annotation.PostConstruct;
import jakarta.ejb.EJB;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.ExternalContext;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import jakarta.servlet.http.HttpSession;

/**
 * Credenciales y conexión de Mercado Libre por empresa (pantalla Empresa). Cada empresa usa su propia aplicación;
 * el Secret se captura pero nunca se vuelve a mostrar.
 */
@ViewScoped
@Named("mercadoLibreBean")
public class MercadoLibreBean implements Serializable {

    private static final Logger LOG = Logger.getLogger(MercadoLibreBean.class.getName());

    @EJB
    private MlService ml;
    private Usuario usuario;
    private final Map<Integer, Boolean> conectadas = new HashMap<>();
    private Integer idEmpresaSel;
    private String appId;
    private String secret;
    private boolean credencialesGuardadas;

    @PostConstruct
    public void init() {
        FacesContext fc = FacesContext.getCurrentInstance();
        HttpSession s = (HttpSession) fc.getExternalContext().getSession(false);
        this.usuario = s == null ? null : (Usuario) s.getAttribute("amxUsr");
        // Resultado del regreso desde Mercado Libre (/resources/ml/callback redirige con ?ml=...)
        String r = fc.getExternalContext().getRequestParameterMap().get("ml");
        if (r != null && !fc.isPostback()) {
            switch (r) {
                case "ok":
                    mensaje(FacesMessage.SEVERITY_INFO, "Cuenta de Mercado Libre conectada");
                    break;
                case "cancelado":
                    mensaje(FacesMessage.SEVERITY_WARN, "Se canceló la conexión con Mercado Libre");
                    break;
                case "denegado":
                    mensaje(FacesMessage.SEVERITY_ERROR, "Solo el administrador de la empresa puede conectar Mercado Libre");
                    break;
                default:
                    mensaje(FacesMessage.SEVERITY_ERROR, "No se pudo conectar con Mercado Libre. Inténtalo de nuevo.");
            }
        }
    }

    private boolean puedeAdministrar(Integer idEmpresa) {
        return usuario != null && idEmpresa != null
                && (Boolean.TRUE.equals(usuario.getSuper1())
                || (Boolean.TRUE.equals(usuario.getAdmin()) && usuario.getIdEmpresa() != null
                && idEmpresa.equals(usuario.getIdEmpresa().getIdEmpresa())));
    }

    /** Botón visible solo para quien puede administrar esa empresa. */
    public boolean puedeConectar(Empresa e) {
        return e != null && puedeAdministrar(e.getIdEmpresa());
    }

    public boolean conectada(Empresa e) {
        if (e == null || e.getIdEmpresa() == null) {
            return false;
        }
        return conectadas.computeIfAbsent(e.getIdEmpresa(), id -> {
            try {
                return ml.conectada(id);
            } catch (Exception ex) {
                return false;
            }
        });
    }

    /** Abre el diálogo con los datos de la empresa elegida (el Secret nunca se carga). */
    public void configurar(Empresa e) {
        this.secret = null;
        if (e == null || !puedeAdministrar(e.getIdEmpresa())) {
            this.idEmpresaSel = null;
            mensaje(FacesMessage.SEVERITY_ERROR, "No tienes permiso para configurar Mercado Libre");
            return;
        }
        this.idEmpresaSel = e.getIdEmpresa();
        this.appId = ml.appId(this.idEmpresaSel);
        this.credencialesGuardadas = this.appId != null;
        org.primefaces.PrimeFaces.current().executeScript("PF('popmercadolibre').show();");
    }

    public void guardar() {
        if (!puedeAdministrar(idEmpresaSel)) {
            mensaje(FacesMessage.SEVERITY_ERROR, "No tienes permiso para configurar Mercado Libre");
            return;
        }
        try {
            ml.guardarCredenciales(idEmpresaSel, appId, secret);
            this.secret = null;
            this.credencialesGuardadas = true;
            conectadas.remove(idEmpresaSel);
            mensaje(FacesMessage.SEVERITY_INFO, "Credenciales guardadas");
        } catch (IllegalArgumentException | IllegalStateException ex) {
            mensaje(FacesMessage.SEVERITY_ERROR, ex.getMessage());
        } catch (Exception ex) {
            LOG.log(Level.WARNING, "No se pudieron guardar las credenciales de Mercado Libre", ex);
            mensaje(FacesMessage.SEVERITY_ERROR, "No se pudieron guardar las credenciales");
        }
    }

    public void conectar() {
        FacesContext fc = FacesContext.getCurrentInstance();
        try {
            if (!puedeAdministrar(idEmpresaSel)) {
                mensaje(FacesMessage.SEVERITY_ERROR, "No tienes permiso para conectar Mercado Libre");
                return;
            }
            ExternalContext ec = fc.getExternalContext();
            String nonce = MlService.nuevoNonce();
            ((HttpSession) ec.getSession(true)).setAttribute("mlNonce", nonce);
            ec.redirect(ml.urlConexion(idEmpresaSel, nonce));
        } catch (IllegalStateException ex) {
            mensaje(FacesMessage.SEVERITY_ERROR, ex.getMessage());
        } catch (Exception ex) {
            LOG.log(Level.WARNING, "No se pudo iniciar la conexión con Mercado Libre", ex);
            mensaje(FacesMessage.SEVERITY_ERROR, "No se pudo iniciar la conexión con Mercado Libre");
        }
    }

    public void desconectar() {
        if (!puedeAdministrar(idEmpresaSel)) {
            mensaje(FacesMessage.SEVERITY_ERROR, "No tienes permiso para desconectar Mercado Libre");
            return;
        }
        try {
            ml.desconectar(idEmpresaSel);
            conectadas.put(idEmpresaSel, false);
            mensaje(FacesMessage.SEVERITY_INFO, "Cuenta de Mercado Libre desconectada");
        } catch (Exception ex) {
            LOG.log(Level.WARNING, "No se pudo desconectar Mercado Libre", ex);
            mensaje(FacesMessage.SEVERITY_ERROR, "No se pudo desconectar Mercado Libre");
        }
    }

    private static void mensaje(FacesMessage.Severity sev, String texto) {
        FacesContext.getCurrentInstance().addMessage(null, new FacesMessage(sev, texto, ""));
    }

    public boolean isConectadaSel() {
        return idEmpresaSel != null && conectadas.computeIfAbsent(idEmpresaSel, id -> ml.conectada(id));
    }

    public boolean isCredencialesGuardadas() {
        return credencialesGuardadas;
    }

    public String getUrlRetorno() {
        return ml.urlRetorno();
    }

    public String getUrlNotificaciones() {
        return ml.urlNotificaciones();
    }

    public String getAppId() {
        return appId;
    }

    public void setAppId(String appId) {
        this.appId = appId;
    }

    public String getSecret() {
        return null;   // el Secret nunca se devuelve a la pantalla
    }

    public void setSecret(String secret) {
        this.secret = secret;
    }
}
