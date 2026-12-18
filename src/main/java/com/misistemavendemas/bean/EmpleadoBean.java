package com.misistemavendemas.bean;

import com.misistemavendemas.util.FacesUtil;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.ResourceBundle;
import java.util.logging.Level;
import java.util.logging.Logger;
import jakarta.annotation.PostConstruct;
import jakarta.inject.Named;
import jakarta.faces.view.ViewScoped;
import jakarta.faces.context.ExternalContext;
import jakarta.faces.context.FacesContext;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import jakarta.servlet.http.HttpSession;
import com.misistemavendemas.entities.Empleado;
import com.misistemavendemas.entities.EmpleadoTienda;
import com.misistemavendemas.entities.Empresa;
import com.misistemavendemas.entities.Persona;
import com.misistemavendemas.entities.Puesto;
import com.misistemavendemas.entities.Tienda;
import com.misistemavendemas.entities.Usuario;
import jakarta.annotation.Resource;
import jakarta.inject.Inject;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.SystemException;
import jakarta.transaction.UserTransaction;
import org.primefaces.PrimeFaces;

/**
 *
 * @author ATahualpa
 */
@ViewScoped
@Named("empleadoBean")
public class EmpleadoBean implements Serializable {
    @Inject
    private PersonaBean personaBean;
    @Inject
    private EmpleadoTiendaBean empleadoTiendaBean;
    private static final Logger LOG = Logger.getLogger(EmpleadoBean.class.getCanonicalName());
    @PersistenceContext(unitName = "amx-corePU")
    private EntityManager em;
    @Resource
    private UserTransaction uTx;
    ResourceBundle bundle;
    private Query query = null;
    
    private Empresa empresa;
    private Empleado empleado;
    private EmpleadoTienda empleadoTienda;
    
    private List<Empleado> lstEmpleado;
    private List<Puesto> lstPuesto;
    private List<Tienda> lstTienda;

    public List<Tienda> getLstTienda() {
        return lstTienda;
    }

    public void setLstTienda(List<Tienda> lstTienda) {
        this.lstTienda = lstTienda;
    }

    public EmpleadoTienda getEmpleadoTienda() {
        return empleadoTienda;
    }

    public void setEmpleadoTienda(EmpleadoTienda empleadoTienda) {
        this.empleadoTienda = empleadoTienda;
    }
    
    public Empresa getEmpresa() {
        return empresa;
    }

    public void setEmpresa(Empresa empresa) {
        this.empresa = empresa;
    }

    public Empleado getEmpleado() {
        return empleado;
    }

    public void setEmpleado(Empleado empleado) {
        this.empleado = empleado;
    }

    public List<Puesto> getLstPuesto() {
        return lstPuesto;
    }

    public void setLstPuesto(List<Puesto> lstPuesto) {
        this.lstPuesto = lstPuesto;
    }
    
    public List<Empleado> getLstEmpleado() {
        return lstEmpleado;
    }

    public void setLstEmpleado(List<Empleado> lstEmpleado) {
        this.lstEmpleado = lstEmpleado;
    }

    public EmpleadoBean() {
        empleadoTienda = new EmpleadoTienda();
    }
    
    @PostConstruct
    void init(){
        try {
            /* Se carga usuario desde la sesión */
            FacesContext fc = FacesContext.getCurrentInstance();
            ExternalContext ec = fc.getExternalContext();
            ec.getSession(true);
            ec.getFlash().setKeepMessages(true);
            this.bundle = ResourceBundle.getBundle("mensaje", fc.getViewRoot().getLocale());
//            if (!fc.isPostback()) {
                HttpSession session = (HttpSession) ec.getSession(false);
                Usuario usuario = (Usuario) session.getAttribute("amxUsr");
                if(usuario != null){
                    this.empresa = usuario.getIdEmpresa();
                }
//            }
            cargarEmpleados();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }
    
    public void cargarEmpleados(){
        try {
            this.query = this.em.createQuery("SELECT e FROM Empleado e WHERE e.idEmpresa = :idEmpresa "
                    + "ORDER BY e.idPersona.primerApellido, e.idPersona.segundoApellido, "
                    + "e.idPersona.nombre", Empleado.class);
            this.query.setParameter("idEmpresa", this.empresa);
            this.lstEmpleado = new ArrayList<Empleado>();
            this.lstEmpleado = this.query.getResultList();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }
    }
    
    public List<Empleado> cargarEmpleados(Empresa empresa){
        List<Empleado> lstEmpleados = new ArrayList<>();
        try {
            this.query = this.em.createQuery("SELECT e FROM Empleado e WHERE e.idEmpresa = :idEmpresa "
                    + "ORDER BY e.idPersona.primerApellido, e.idPersona.segundoApellido, "
                    + "e.idPersona.nombre", Empleado.class);
            this.query.setParameter("idEmpresa", empresa);
            lstEmpleados = new ArrayList<Empleado>();
            lstEmpleados = this.query.getResultList();            
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }        
        return lstEmpleados;
    }
    
    public List<Empleado> cargarEmpleadosActivos(Empresa empresa){
        List<Empleado> lstEmpleados = new ArrayList<>();
        try {
            this.query = this.em.createQuery("SELECT e FROM Empleado e WHERE e.idEmpresa = :idEmpresa "
                    + "AND e.baja = false "
                    + "ORDER BY e.idPersona.primerApellido, e.idPersona.segundoApellido, "
                    + "e.idPersona.nombre", Empleado.class);
            this.query.setParameter("idEmpresa", empresa);
            lstEmpleados = new ArrayList<Empleado>();
            lstEmpleados = this.query.getResultList();            
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }        
        return lstEmpleados;
    }
    
    private void cargarPuestos(){
        try {
            this.query = this.em.createQuery("SELECT p FROM Puesto p WHERE p.baja = false "
                    + "AND p.idEmpresa = :idEmpresa ORDER BY p.descripcion", Puesto.class);
            this.query.setParameter("idEmpresa", this.empresa);
            this.lstPuesto = new ArrayList<>();
            this.lstPuesto = this.query.getResultList();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }
    
    private void cargarTiendas(){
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
    
    public void nuevo_empleado(){
        try{
            PrimeFaces current = PrimeFaces.current();
            this.empleado = new Empleado();
            if(this.empresa != null){
                this.empleado.setIdEmpresa(this.empresa);  
            }            
            
            consecutivo_empleado(this.empleado);
            
            this.empleadoTienda = new EmpleadoTienda();    
            cargarPuestos();
            cargarTiendas();
            current.executeScript("PF('popempleado').show();");
        }catch(Exception ee){
            LOG.log(Level.SEVERE, null, ee);
        }
    }
    
    private void consecutivo_empleado(Empleado emp){
        try{
            /* Se busca el último consecutivo de la tienda */
            Integer numeroEmpleado = null;
            try{
                numeroEmpleado = this.em.createQuery("SELECT e.numeroEmpleado FROM Empleado e WHERE e.idEmpresa = :idEmpresa ORDER BY e.numeroEmpleado DESC", Integer.class)
                    .setParameter("idEmpresa", this.empresa)
                    .setMaxResults(1)
                    .getSingleResult();
            }catch(Exception ee){}
            if(numeroEmpleado == null)
            {
                numeroEmpleado = 1;
            }else{
                numeroEmpleado = numeroEmpleado+1;
            }
            emp.setNumeroEmpleado(numeroEmpleado);
        }catch(Exception ee){
            LOG.log(Level.SEVERE, null, ee);
        }
    }
    
    public void editar_empleado(Empleado empleado){
        try{
            PrimeFaces current = PrimeFaces.current();
            this.empleado = new Empleado();
            this.empleado = empleado;
            this.empleadoTienda = this.empleadoTiendaBean.cargar(this.empleado);
            cargarPuestos();
            cargarTiendas();
            current.executeScript("PF('popempleado').show();");
        }catch(Exception ee){
            LOG.log(Level.SEVERE, null, ee);
        }
    }
    
    public void borrar_empleado(Empleado empleado){
        try {
            PrimeFaces current = PrimeFaces.current();
            this.empleado = new Empleado();
            this.empleado = empleado;
            this.empleado.setMotivoSalida("");
            current.executeScript("PF('popbajaempleado').show();");
        } catch (Exception ee) {
            try {
                uTx.rollback();
                LOG.log(Level.SEVERE, null, ee);
            } catch (IllegalStateException ex) {
                Logger.getLogger(EmpleadoBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SecurityException ex) {
                Logger.getLogger(EmpleadoBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SystemException ex) {
                Logger.getLogger(EmpleadoBean.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }
    
    public void baja_empleado(){
        try {
            uTx.begin();
            this.empleado.setBaja(Boolean.TRUE);
            //this.empleado.setFechaEgreso(MyUtil.convertirToDate(configuracionBean.getConfigurationDateTime()));
            this.empleado.setFechaEgreso(new Date());
            this.em.merge(this.empleado);
            uTx.commit();
            this.empleadoTiendaBean.baja_empleado_tienda(this.empleado);
            cargarEmpleados();
            PrimeFaces current = PrimeFaces.current();
            current.executeScript("PF('popbajaempleado').hide();");
            FacesUtil.addSuccessMessage(null, bundle.getString("empleado_baja"), "");
        } catch (Exception ee) {
            try {
                uTx.rollback();
                LOG.log(Level.SEVERE, null, ee);
            } catch (IllegalStateException ex) {
                Logger.getLogger(EmpleadoBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SecurityException ex) {
                Logger.getLogger(EmpleadoBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SystemException ex) {
                Logger.getLogger(EmpleadoBean.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }
    
    public void activar_empleado(Empleado empleado){
        try {
            uTx.begin();
            empleado.setBaja(Boolean.FALSE);
            empleado.setFechaEgreso(null);
            this.em.merge(empleado);
            uTx.commit();
            cargarEmpleados();
            FacesUtil.addSuccessMessage(null, bundle.getString("empleado_reactivo"), "");
        } catch (Exception ee) {
            try {
                uTx.rollback();
                LOG.log(Level.SEVERE, null, ee);
            } catch (IllegalStateException ex) {
                Logger.getLogger(EmpleadoBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SecurityException ex) {
                Logger.getLogger(EmpleadoBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SystemException ex) {
                Logger.getLogger(EmpleadoBean.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }
    
    public void asignar_persona_empleado(){
        try{
            if(this.personaBean.getPersona() != null){
                if(this.personaBean.getPersona().getIdPersona() != null){
                    this.empleado.setIdPersona(this.personaBean.getPersona());
                }            
            }
        }catch(Exception ee){
            LOG.log(Level.SEVERE, null, ee);
        }
    }
    
    public void agregar_persona(){
        try {
            PrimeFaces current = PrimeFaces.current();
            if(this.empresa != null){
                this.personaBean.setEmpresa(this.empresa);  
            }else{
                this.personaBean.setEmpresa(new Empresa());
            }
            
            if(this.empleado.getIdPersona() != null){                
                this.personaBean.cargarPersona(this.empleado.getIdPersona());
            }else{
                this.personaBean.setPersona(new Persona());
            }            
            this.personaBean.setRepresentante(Boolean.FALSE);
            current.executeScript("PF('poppersona').show();");
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }
    }
    
    public void guardar(){
        try{
            if(this.empleado.getIdEmpleado() == null){
                crear();
            }else{
                actualizar();
            }
            PrimeFaces.current().executeScript("PF('popempleado').hide();");
        }catch(Exception ee){
            LOG.log(Level.SEVERE, null, ee);
        }
    }
    
    private void crear() {
        try {
            uTx.begin();
            this.empleado.setBaja(Boolean.FALSE);
            this.empleado.setFechaIngreso(new Date());
            this.em.persist(this.empleado);
            this.em.flush();
            uTx.commit();            
            if(this.empleado.getIdEmpleado() != null){
                this.empleadoTiendaBean.setEmpleado(this.empleado);
                this.empleadoTiendaBean.setEmpleadoTienda(this.empleadoTienda);
                this.empleadoTiendaBean.guardar();
            }
            
            FacesUtil.addSuccessMessage(null, bundle.getString("registro_satisfactorio"), "");
        } catch (Exception ee) {
            try {
                uTx.rollback();
            } catch (IllegalStateException ex) {
                Logger.getLogger(EmpleadoBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SecurityException ex) {
                Logger.getLogger(EmpleadoBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SystemException ex) {
                Logger.getLogger(EmpleadoBean.class.getName()).log(Level.SEVERE, null, ex);
            }
            LOG.log(Level.SEVERE, null, ee);
        }
    }

    private void actualizar() {
        try {
            uTx.begin();
            this.em.merge(this.empleado);
            uTx.commit();
            
            if(this.empleado.getIdEmpleado() != null){
                this.empleadoTiendaBean.setEmpleado(this.empleado);
                this.empleadoTiendaBean.setEmpleadoTienda(this.empleadoTienda);
                this.empleadoTiendaBean.guardar();
            }
            
            FacesUtil.addSuccessMessage(null, bundle.getString("actualizacion_satisfactoria"), "");
        } catch (Exception ee) {
            try {
                uTx.rollback();
                LOG.log(Level.SEVERE, null, ee);
            } catch (IllegalStateException ex) {
                Logger.getLogger(EmpleadoBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SecurityException ex) {
                Logger.getLogger(EmpleadoBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SystemException ex) {
                Logger.getLogger(EmpleadoBean.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }
}
