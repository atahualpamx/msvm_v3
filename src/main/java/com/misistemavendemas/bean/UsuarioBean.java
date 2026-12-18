/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package com.misistemavendemas.bean;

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
import com.misistemavendemas.entities.Empleado;
import com.misistemavendemas.entities.Perfil;
import com.misistemavendemas.entities.Usuario;
import com.misistemavendemas.util.MyUtil;
import com.misistemavendemas.util.PasswordUtil;
import com.misistemavendemas.util.TxUtil;
import jakarta.annotation.Resource;
import jakarta.inject.Inject;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.SystemException;
import jakarta.transaction.UserTransaction;
import org.primefaces.PrimeFaces;
import org.primefaces.event.CellEditEvent;

/**
 *
 * @author ATahualpa
 */
@ViewScoped
@Named("usuarioBean")
public class UsuarioBean implements Serializable {

    private static final Logger LOG = Logger.getLogger(UsuarioBean.class.getCanonicalName());
    @PersistenceContext(unitName = "amx-corePU")
    private EntityManager em;
    @Resource
    private UserTransaction uTx;
    @Inject
    private ConfiguracionBean configuracionBean;
    ResourceBundle bundle;
    private Query query = null;
    private Empresa empresa;
    private Usuario usuario;
    private String passTmp;
    private boolean mostrarPass;
    private List<Usuario> lstUsuario;
    private List<Perfil> lstPerfil;
    private List<Empleado> lstEmpleado;

    public boolean isMostrarPass() {
        return mostrarPass;
    }

    public void setMostrarPass(boolean mostrarPass) {
        this.mostrarPass = mostrarPass;
    }

    public String getPassTmp() {
        return passTmp;
    }

    public void setPassTmp(String passTmp) {
        this.passTmp = passTmp;
    }

    public List<Empleado> getLstEmpleado() {
        return lstEmpleado;
    }

    public void setLstEmpleado(List<Empleado> lstEmpleado) {
        this.lstEmpleado = lstEmpleado;
    }

    public List<Perfil> getLstPerfil() {
        return lstPerfil;
    }

    public void setLstPerfil(List<Perfil> lstPerfil) {
        this.lstPerfil = lstPerfil;
    }

    public Empresa getEmpresa() {
        return empresa;
    }

    public void setEmpresa(Empresa empresa) {
        this.empresa = empresa;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public void setUsuario(Usuario usuario) {
        this.usuario = usuario;
    }

    public List<Usuario> getLstUsuario() {
        return lstUsuario;
    }

    public void setLstUsuario(List<Usuario> lstUsuario) {
        this.lstUsuario = lstUsuario;
    }

    public UsuarioBean() {
        usuario = new Usuario();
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
            }
            cargarUsuarios();
            cargar_perfiles(this.empresa);
            cargarEmpleados(this.empresa);
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void cargarUsuarios() {
        try {
            this.query = this.em.createQuery("SELECT p FROM Usuario p WHERE p.baja = false "
                    + "AND p.idEmpresa = :idEmpresa ORDER BY p.nombreUsuario", Usuario.class);
            this.query.setParameter("idEmpresa", this.empresa);
            this.lstUsuario = new ArrayList<>();
            this.lstUsuario = this.query.getResultList();
            this.mostrarPass = false;
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    private void cargarEmpleados(Empresa empresa) {
        try {
            this.query = this.em.createQuery("SELECT p FROM Empleado p WHERE p.baja = false AND p.idEmpresa = :idEmpresa "
                    + "ORDER BY p.idPersona.primerApellido, p.idPersona.segundoApellido, p.idPersona.nombre", Empleado.class);
            this.query.setParameter("idEmpresa", empresa);
            this.lstEmpleado = new ArrayList<>();
            this.lstEmpleado = this.query.getResultList();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    /**
     * Método que valida si la empresa ha alcanzado el límite de usuarios
     * permitidos según su Plan de Ventas.
     *
     * @return true si PUEDE crear más usuarios; false si alcanzó el límite.
     */
    public boolean validarLimiteUsuarios() {
        try {
            // Si la empresa no tiene un plan asignado, se puede permitir o bloquear según la regla de negocio
            if (this.empresa == null || this.empresa.getSuscripcion().getIdPlanVenta() == null) {
                return true;
            }

            Integer maxUsuarios = this.empresa.getSuscripcion().getIdPlanVenta().getMaxUsuarios();

            // Si el límite es -1 o null, representa usuarios ilimitados
            if (maxUsuarios == null || maxUsuarios == -1) {
                return true;
            }

            // Consultar la cantidad actual de usuarios activos (sin baja lógica)
            Query qCount = this.em.createQuery(
                    "SELECT COUNT(u) FROM Usuario u WHERE u.baja = false AND u.idEmpresa = :idEmpresa",
                    Long.class
            );
            qCount.setParameter("idEmpresa", this.empresa);
            Long totalUsuarios = (Long) qCount.getSingleResult();

            return totalUsuarios < maxUsuarios;
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error al validar el límite de usuarios por plan", e);
            return false;
        }
    }

    public void nuevo_usuario() {
        // Validar límite de usuarios del plan de ventas antes de abrir el diálogo
        if (!validarLimiteUsuarios()) {
            Integer max = (this.empresa != null && this.empresa.getSuscripcion().getIdPlanVenta() != null)
                    ? this.empresa.getSuscripcion().getIdPlanVenta().getMaxUsuarios() : 0;

            FacesUtil.addErrorMessage(null,
                    "Ha alcanzado el límite máximo de " + max + " usuarios permitidos en su plan actual. Por favor actualice su plan para registrar más usuarios.",
                    "");
            return;
        }

        this.usuario = new Usuario();
        this.usuario.setIdEmpresa(this.empresa);
        this.usuario.setAdmin(false);
        this.usuario.setSuper1(false);
        cargar_perfiles(this.empresa);
        cargarEmpleados(this.empresa);
        PrimeFaces current = PrimeFaces.current();
        current.executeScript("PF('popusuario').show();");
    }

    public void guardar() {
        if (this.usuario.getIdUsuario() == null) {
            // Doble validación en la capa de persistencia/backend
            if (!validarLimiteUsuarios()) {
                FacesUtil.addErrorMessage(null,
                        "No es posible crear el usuario. Ha alcanzado el límite permitido en su plan de suscripción.",
                        "");
                return;
            }

            this.passTmp = PasswordGenerator.getPassword(
                    PasswordGenerator.MINUSCULAS + PasswordGenerator.MAYUSCULAS, 10);
            this.usuario.setPassword(PasswordUtil.hash(this.passTmp));
            crear();
            this.mostrarPass = true;
        } else {
            actualizar();
            this.mostrarPass = false;
        }
    }

    private void cargar_perfiles(Empresa empresa) {
        try {
            this.query = this.em.createQuery("SELECT p FROM Perfil p WHERE p.baja = false "
                    + "AND p.idEmpresa = :idEmpresa ORDER BY p.descripcion", Perfil.class);
            this.query.setParameter("idEmpresa", empresa);
            lstPerfil = new ArrayList<>();
            lstPerfil = this.query.getResultList();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }
    }

    public void restaurar_password(Usuario usuario) {
        try {
            uTx.begin();
            String password = PasswordGenerator.getPassword(PasswordGenerator.MINUSCULAS
                    + PasswordGenerator.MAYUSCULAS, 10);
            usuario.setPassword(PasswordUtil.hash(password));
            this.em.merge(usuario);
            this.em.flush();
            uTx.commit();
            FacesUtil.addSuccessMessage(null, password, "");
        } catch (Exception ee) {
            TxUtil.rollback(uTx);
            LOG.log(Level.SEVERE, ee.getMessage(), ee);
        }
    }

    public void editar_usuario(Usuario usuario) {
        this.usuario = usuario;
        cargar_perfiles(this.empresa);
        cargarEmpleados(this.empresa);
        PrimeFaces current = PrimeFaces.current();
        current.executeScript("PF('popusuario').show();");
    }

    public void borrar_usuario(Usuario usuario) {
        try {
            uTx.begin();
            usuario.setBaja(Boolean.TRUE);
            usuario.setFechaBaja(MyUtil.convertirToDate(configuracionBean.getConfigurationDateTime()));
            this.em.merge(usuario);
            this.em.flush();
            uTx.commit();
            cargarUsuarios();
            FacesUtil.addSuccessMessage(null, this.bundle.getString("registro_baja"), "");
        } catch (Exception ee) {
            TxUtil.rollback(uTx);
            LOG.log(Level.SEVERE, ee.getMessage(), ee);
        }
    }

    private void crear() {
        try {
            uTx.begin();
            this.usuario.setFechaAlta(MyUtil.convertirToDate(configuracionBean.getConfigurationDateTime()));
            this.usuario.setBaja(Boolean.FALSE);
            this.usuario.setPassword(MyUtil.toMD5(this.usuario.getPassword()));
            this.em.persist(this.usuario);
            this.em.flush();
            uTx.commit();
            FacesUtil.addSuccessMessage(null, this.bundle.getString("registro_satisfactorio"), "");
        } catch (Exception ee) {
            TxUtil.rollback(uTx);
            LOG.log(Level.SEVERE, null, ee);
        }
    }

    private void actualizar() {
        try {
            uTx.begin();
            this.usuario.setPassword(this.usuario.getPassword());
            this.em.merge(this.usuario);
            uTx.commit();
            FacesUtil.addSuccessMessage(null, this.bundle.getString("actualizacion_satisfactoria"), "");
        } catch (Exception ee) {
            TxUtil.rollback(uTx);
            LOG.log(Level.SEVERE, null, ee);
        }
    }

    private Boolean is_en_uso(Usuario usuario) {
        try {
            this.query = this.em.createQuery("SELECT e FROM Usuario e "
                    + "WHERE e.baja = false AND e.idUsuario = :idUsuario", Usuario.class);
            this.query.setParameter("idUsuario", usuario.getIdUsuario());
            return (this.query.getResultList().size() > 0);
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }

        return false;
    }

    public void onCellEdit(CellEditEvent event) {
        Object oldValue = event.getOldValue();
        Object newValue = event.getNewValue();
        Usuario select = lstUsuario.get(event.getRowIndex());
        if (newValue != null && !newValue.equals(oldValue)) {
            try {
                uTx.begin();
                this.em.merge(select);
                this.em.flush();
                uTx.commit();
                FacesUtil.addSuccessMessage(null, this.bundle.getString("actualizacion_satisfactoria"), "");
            } catch (Exception ex) {
               TxUtil.rollback(uTx);
               LOG.log(Level.SEVERE, null, ex);
            }
        }
    }
}

class PasswordGenerator {
    public static String NUMEROS = "0123456789";
    public static String MAYUSCULAS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";
    public static String MINUSCULAS = "abcdefghijklmnopqrstuvwxyz";
    //public static String ESPECIALES = "ñÑ";

    public static String getPinNumber() {
        return getPassword(NUMEROS, 4);
    }

    public static String getPassword() {
        return getPassword(8);
    }

    public static String getPassword(int length) {
        return getPassword(NUMEROS + MAYUSCULAS + MINUSCULAS, length);
    }

    public static String getPassword(String key, int length) {
        java.security.SecureRandom rnd = new java.security.SecureRandom();
        StringBuilder pswd = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            pswd.append(key.charAt(rnd.nextInt(key.length())));
        }
        return pswd.toString();
    }
}
