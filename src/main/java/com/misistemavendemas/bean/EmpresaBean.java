package com.misistemavendemas.bean;

import com.misistemavendemas.entities.Configuracion;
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
import com.misistemavendemas.entities.Contacto;
import com.misistemavendemas.entities.Empleado;
import com.misistemavendemas.entities.Empresa;
import com.misistemavendemas.entities.Estado;
import com.misistemavendemas.entities.Pais;
import com.misistemavendemas.entities.Perfil;
import com.misistemavendemas.entities.Persona;
import com.misistemavendemas.entities.Puesto;
import com.misistemavendemas.entities.Usuario;
import com.misistemavendemas.task.TaskResizeImages;
import com.misistemavendemas.util.EncryptDecryptUtil;
import com.misistemavendemas.util.FacesUtil;
import com.misistemavendemas.util.MyUtil;
import java.io.BufferedOutputStream;
import java.io.FileOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ResourceBundle;
import jakarta.annotation.Resource;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.ExternalContext;
import jakarta.faces.context.FacesContext;
import jakarta.inject.Inject;
import jakarta.persistence.PersistenceContext;
import jakarta.servlet.http.HttpSession;
import jakarta.transaction.SystemException;
import jakarta.transaction.UserTransaction;
import org.primefaces.event.FileUploadEvent;
import org.primefaces.model.file.UploadedFile;
import org.primefaces.PrimeFaces;
import org.primefaces.event.FlowEvent;
import org.primefaces.extensions.event.ClipboardErrorEvent;
import org.primefaces.extensions.event.ClipboardSuccessEvent;

/**
 *
 * @author ATahualpa
 */
@ViewScoped
@Named("empresaBean")
public class EmpresaBean implements Serializable {

    @Inject
    private ContactoBean contactoBean;
    @Inject
    private PersonaBean personaBean;
    @Inject
    private ConfiguracionBean configuracionBean;
    private static final Logger LOG = Logger.getLogger(EmpresaBean.class.getCanonicalName());
    @jakarta.inject.Inject
    private com.misistemavendemas.services.BitacoraService bitacoraService;
    @PersistenceContext(unitName = "amx-corePU")
    private EntityManager em;
    @Resource
    private UserTransaction uTx;
    private ResourceBundle bundle;
    private Query query = null;
    private UploadedFile logo;
    private Usuario usuario;
    private List<Empresa> lstEmpresas;
    private Empresa empresa;
    private Contacto contacto;
    private boolean skip;

    public boolean isSkip() {
        return skip;
    }

    public void setSkip(boolean skip) {
        this.skip = skip;
    }

    public List<Empresa> getLstEmpresas() {
        return lstEmpresas;
    }

    public void setLstEmpresas(List<Empresa> lstEmpresas) {
        this.lstEmpresas = lstEmpresas;
    }

    public Empresa getEmpresa() {
        return empresa;
    }

    public void setEmpresa(Empresa empresa) {
        this.empresa = empresa;
    }

    public UploadedFile getLogo() {
        return logo;
    }

    public void setLogo(UploadedFile logo) {
        this.logo = logo;
    }

    public Contacto getContacto() {
        return contacto;
    }

    public void setContacto(Contacto contacto) {
        this.contacto = contacto;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public void setUsuario(Usuario usuario) {
        this.usuario = usuario;
    }

    /**
     * Creates a new instance of EmpresaBean
     */
    public EmpresaBean() {

    }

    @PostConstruct
    public void init() {
        try {
            /* Se carga usuario desde la sesión */
            FacesContext fc = FacesContext.getCurrentInstance();
            ExternalContext ec = fc.getExternalContext();
            ec.getSession(true);
            ec.getFlash().setKeepMessages(true);
            HttpSession session = (HttpSession) ec.getSession(false);
            this.usuario = (Usuario) session.getAttribute("amxUsr");
            cargar_empresas();
            this.bundle = ResourceBundle.getBundle("mensaje", fc.getViewRoot().getLocale());
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void editar_empresa(Empresa emp) {
        PrimeFaces current = PrimeFaces.current();
        this.empresa = emp;
        current.executeScript("PF('popempresa').show();");
    }

    public void borrar_empresa(Empresa emp) {
        try {
            uTx.begin();
            emp.setBaja(true);
            this.em.merge(emp);

            /**
             * Se dan de baja los usuarios relacionados a esa empresa *
             */
            this.query = this.em.createQuery("SELECT u FROM Usuario u WHERE u.idEmpresa = :idEmpresa "
                    + "AND u.baja = false", Usuario.class);
            this.query.setParameter("idEmpresa", emp);
            List<Usuario> lstUsuario = new ArrayList<>();
            lstUsuario = this.query.getResultList();
            //uTx.begin();
            for (Usuario usr : lstUsuario) {
                usr.setBaja(true);
                usr.setFechaBaja(MyUtil.convertirToDate(configuracionBean.getConfigurationDateTime()));
                this.em.merge(usr);
            }
            this.em.flush();
            uTx.commit();

            cargar_empresas();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void nueva_empresa() {
        PrimeFaces current = PrimeFaces.current();
        this.empresa = new Empresa();
        current.executeScript("PF('popempresaadmin').show();");
    }

    public void upload(FileUploadEvent event) {
        try {
            this.logo = event.getFile();
            if (this.logo != null && MyUtil.validarTipoArchivoSoloImagen(this.logo)) {
                // 1. Obtener bytes del archivo subido
                byte[] bytesOriginales = event.getFile().getContent();

                // 2. Redimensionar y comprimir de manera síncrona
                byte[] bytesOptimizados = TaskResizeImages.optimizarImagen(bytesOriginales, 1024, 1024, 0.75f, this.logo.getContentType());

                // 3. Renombrar archivo local
                String pathFile = MyUtil.getVariableAmbiente("path_file");
                Path path = Path.of(pathFile, String.valueOf(this.empresa.getIdEmpresa()), MyUtil.renombrarArchivoConUUID(this.logo.getFileName()));
                Path nombreArchivo = MyUtil.renameIfExists(path);

                // 4. Asignar los bytes optimizados directamente a la entidad
                this.empresa.setLogoArchivo(nombreArchivo.getFileName().toString());
                this.empresa.setLogoEmpresa(bytesOptimizados);
                this.empresa.setMimetype(this.logo.getContentType());

                // 5. Escribir archivo físico local reducido
                if (Files.notExists(path.getParent())) {
                    Files.createDirectories(path.getParent());
                }

                try (BufferedOutputStream writer = new BufferedOutputStream(new FileOutputStream(nombreArchivo.toFile()))) {
                    writer.write(bytesOptimizados);
                    writer.flush();
                }

                FacesUtil.addSuccessMessage(null, this.logo.getFileName() + " " + bundle.getString("archivo_cargado"), "");
            } else {
                FacesUtil.addErrorMessage(null, bundle.getString("archivo_incorrecto"), bundle.getString("extension_inv"));
            }
        } catch (Exception ex) {
            LOG.log(Level.SEVERE, null, ex);
        }
    }

    public String obtenerContacto(Empresa empresa) {
        return contactoBean.obtenerContacto(empresa);
    }

    public void cargar_empresas() {
        try {
            if (this.usuario.getSuper1()) {
                this.query = this.em.createQuery("SELECT e FROM Empresa e WHERE e.baja = false "
                        + "ORDER BY e.razonSocial", Empresa.class);
            } else {
                this.query = this.em.createQuery("SELECT e FROM Empresa e WHERE e.baja = false "
                        + "AND e.idEmpresa = :idEmpresa ORDER BY e.razonSocial", Empresa.class);
                this.query.setParameter("idEmpresa", this.usuario.getIdEmpresa().getIdEmpresa());
            }
            this.lstEmpresas = new ArrayList<Empresa>();
            this.lstEmpresas = this.query.getResultList();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }
    }

    public void guardar() {
        if (this.empresa.getLogoArchivo() == null) {
            this.empresa.setLogoArchivo("");
        }

        if (this.empresa.getIdEmpresa() == null) {
            crear();
        } else {
            actualizar();
        }

        PrimeFaces.current().executeScript("PF('popempresa').hide();");
    }

    private void crear() {
        try {
            uTx.begin();
            String apiToken = MyUtil.generateApiToken(20);
            this.empresa.setApiToken(apiToken);
            this.em.persist(this.empresa);
            this.em.flush();
            uTx.commit();
            this.bitacoraService.registrarAlta("EMPRESA_ALTA", "Empresa", com.misistemavendemas.auditoria.AuditoriaUtil.id(this.empresa), com.misistemavendemas.auditoria.AuditoriaUtil.foto(this.empresa));
            FacesUtil.addSuccessMessage(null, bundle.getString("registro_satisfactorio"), "");
        } catch (Exception ee) {
            try {
                uTx.rollback();
                LOG.log(Level.SEVERE, null, ee);
            } catch (IllegalStateException ex) {
                Logger.getLogger(EmpresaBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SecurityException ex) {
                Logger.getLogger(EmpresaBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SystemException ex) {
                Logger.getLogger(EmpresaBean.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }

    private void actualizar() {
        try {
            java.util.Map<String, String> antesAud = this.bitacoraService.fotoActual(com.misistemavendemas.entities.Empresa.class, com.misistemavendemas.auditoria.AuditoriaUtil.id(this.empresa));
            uTx.begin();
            this.em.merge(this.empresa);
            uTx.commit();
            this.bitacoraService.registrarCambio("EMPRESA_MODIFICADA", "Empresa", com.misistemavendemas.auditoria.AuditoriaUtil.id(this.empresa), antesAud, com.misistemavendemas.auditoria.AuditoriaUtil.foto(this.empresa));
            FacesUtil.addSuccessMessage(null, bundle.getString("actualizacion_satisfactoria"), "");
        } catch (Exception ee) {
            try {
                uTx.rollback();
                LOG.log(Level.SEVERE, null, ee);
            } catch (IllegalStateException ex) {
                Logger.getLogger(EmpresaBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SecurityException ex) {
                Logger.getLogger(EmpresaBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SystemException ex) {
                Logger.getLogger(EmpresaBean.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }

    public void guardar_primera_vez() {
        FacesContext fc = FacesContext.getCurrentInstance();
        try {
            /* Se guarda el registro de la empresa */
            uTx.begin();

            this.empresa.setLogoArchivo("");
            this.em.persist(this.empresa);

            /* Se crea un empleado para poder registrar un usuario */
            Persona p = new Persona();
            p.setIdEmpresa(this.empresa);
            p.setNombre("ADMINISTRADOR");
            p.setPrimerApellido("GENERAL");
            p.setBaja(Boolean.FALSE);
            this.em.persist(p);

            Configuracion c = new Configuracion();
            c.setIdEmpresa(this.empresa);
            c.setMostrarPrecioEtiqueta(Boolean.FALSE);
            this.em.persist(c);

            /* Se crea un puesto */
            Puesto puesto = new Puesto();
            puesto.setIdEmpresa(this.empresa);
            puesto.setDescripcion("GERENTE");
            puesto.setBaja(Boolean.FALSE);
            this.em.persist(puesto);

            /* Se crea un empleado nuevo */
            Empleado e = new Empleado();
            e.setIdPersona(p);
            e.setIdEmpresa(this.empresa);
            e.setIdPuesto(puesto);
            e.setFechaIngreso(MyUtil.convertirToDate(configuracionBean.getConfigurationDateTime()));
            e.setBaja(Boolean.FALSE);
            this.em.persist(e);

            /* Se crea un perfil */
            Perfil perfil = new Perfil();
            perfil.setDescripcion("Admin");
            perfil.setIdEmpresa(this.empresa);
            this.em.persist(perfil);

            /* Se crea el usuario */
            String password = PasswordGenerator.getPassword(
                    PasswordGenerator.MINUSCULAS
                    + PasswordGenerator.MAYUSCULAS, 10);

            Usuario u = new Usuario();
            u.setNombreUsuario("admin");
            u.setIdPerfil(perfil);
            u.setIdEmpresa(this.empresa);
            u.setIdEmpleado(e);
            u.setFechaAlta(MyUtil.convertirToDate(configuracionBean.getConfigurationDateTime()));
            u.setAdmin(Boolean.TRUE);
            u.setPassword(MyUtil.toMD5(password));
            u.setBaja(Boolean.FALSE);
            this.em.persist(u);

            this.em.flush();
            uTx.commit();

            StringBuilder mensaje = new StringBuilder();
            mensaje.append("ID Empresa: ").append(e.getIdEmpresa().getIdEmpresa()).append("<br/>");
            mensaje.append("Usuario: ").append(u.getNombreUsuario()).append("<br/>");
            mensaje.append("Contraseña: ").append(password);

            PrimeFaces.current().executeScript("PF('popempresaadmin').hide();");
            fc.addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_INFO, this.bundle.getString("registro_satisfactorio"), mensaje.toString()));

        } catch (Exception ee) {
            try {
                if (uTx != null) {
                    uTx.rollback();
                }
            } catch (Exception ex) {
                Logger.getLogger(EmpresaBean.class.getName()).log(Level.SEVERE, "Error al revertir la transacción", ex);
            }
            LOG.log(Level.SEVERE, "Error en guardar_primera_vez: ", ee);
            fc.addMessage(null, new FacesMessage(FacesMessage.SEVERITY_ERROR, ee.getMessage(), ""));
        }
    }

    public void agregarContacto(Empresa empresa) {
        try {
            PrimeFaces current = PrimeFaces.current();
            this.contactoBean.setMostrarChecks(true);
            this.contactoBean.setEstado(new Estado());
            this.contactoBean.setPais(new Pais());
            this.contactoBean.setContacto(new Contacto());
            this.contactoBean.getContacto().setIdEmpresa(empresa);
            this.contactoBean.cargarContactoExistente(empresa);
            current.executeScript("PF('popcontacto').show();");
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }
    }

    public void agregarRepresentante() {
        try {
            PrimeFaces current = PrimeFaces.current();
            if (this.empresa != null) {
                this.personaBean.setEmpresa(this.empresa);
            } else {
                this.personaBean.setEmpresa(new Empresa());
            }
            if (this.empresa.getIdPersona() != null) {
                this.personaBean.cargarPersona(this.empresa.getIdPersona());
            } else {
                this.personaBean.setPersona(new Persona());
            }
            this.personaBean.setRepresentante(Boolean.TRUE);
            current.executeScript("PF('poprepresentante').show();");
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }
    }

    public String mostrarImagen(Empresa emp) {
        if (emp == null) {
            emp = this.empresa;
        }

        String strLogo = "";
        try {
            String path_file = ""; //MyUtil.getVariableAmbiente("path_file");
            Path path = Path.of(path_file, String.valueOf(emp.getIdEmpresa()), emp.getLogoArchivo() == null ? "" : emp.getLogoArchivo());
            String img = EncryptDecryptUtil.encriptar(path.toString());
            strLogo = "/foto?imagepath=" + img;
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }
        return strLogo;
    }

    public String onFlowProcess(FlowEvent evt) {
        if (skip) {
            skip = false; //reset in case user goes back
            return "confirm";
        } else {
            return evt.getNewStep();
        }
    }

    public void generarApiToken() {
        this.empresa.setApiToken(MyUtil.generateApiToken(this.empresa.getRazonSocial(), "autorizado"));
    }

    public void successListener(final ClipboardSuccessEvent successEvent) {
        FacesUtil.addSuccessMessage(null, "Texto copiado", "");
    }

    public void errorListener(final ClipboardErrorEvent errorEvent) {
        FacesUtil.addErrorMessage(null, "Error al copiar el texto", "");
    }
}
