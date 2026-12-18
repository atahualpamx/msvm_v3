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
import com.misistemavendemas.entities.Contacto;
import com.misistemavendemas.entities.Marca;
import com.misistemavendemas.entities.Proveedor;
import com.misistemavendemas.entities.ProveedorMarca;
import com.misistemavendemas.entities.Usuario;
import java.util.Collections;
import java.util.Comparator;
import jakarta.annotation.Resource;
import jakarta.inject.Inject;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.SystemException;
import jakarta.transaction.UserTransaction;
import org.primefaces.PrimeFaces;
import org.primefaces.model.DualListModel;

/**
 *
 * @author ATahualpa
 */
@ViewScoped
@Named("proveedorBean")
public class ProveedorBean implements Serializable {
    @Inject
    private MarcaBean marcaBean;
    @Inject
    private ContactoBean contactoBean;
    private static final Logger LOG = Logger.getLogger(ProveedorBean.class.getCanonicalName());
    @PersistenceContext(unitName = "amx-corePU")
    private EntityManager em;
    @Resource
    private UserTransaction uTx;
    ResourceBundle bundle;
    private Query query = null;
    private Empresa empresa;
    private Proveedor proveedor;
    private List<Proveedor> lstProveedor;
    private List<ProveedorMarca> lstProveedorMarca;
    private List<Marca> lstMarcas;
    private List<Marca> lstMarcaSeleccionadas;
    private List<Marca> lstMarcasEnBD;

    public List<Marca> getLstMarcas() {
        return lstMarcas;
    }

    public void setLstMarcas(List<Marca> lstMarcas) {
        this.lstMarcas = lstMarcas;
    }

    public List<Marca> getLstMarcaSeleccionadas() {
        return lstMarcaSeleccionadas;
    }

    public void setLstMarcaSeleccionadas(List<Marca> lstMarcaSeleccionadas) {
        this.lstMarcaSeleccionadas = lstMarcaSeleccionadas;
    }

    public List<Marca> getLstMarcasEnBD() {
        return lstMarcasEnBD;
    }

    public void setLstMarcasEnBD(List<Marca> lstMarcasEnBD) {
        this.lstMarcasEnBD = lstMarcasEnBD;
    }

    public List<ProveedorMarca> getLstProveedorMarca() {
        return lstProveedorMarca;
    }

    public void setLstProveedorMarca(List<ProveedorMarca> lstProveedorMarca) {
        this.lstProveedorMarca = lstProveedorMarca;
    }

    public Empresa getEmpresa() {
        return empresa;
    }

    public void setEmpresa(Empresa empresa) {
        this.empresa = empresa;
    }

    public Proveedor getProveedor() {
        return proveedor;
    }

    public void setProveedor(Proveedor proveedor) {
        this.proveedor = proveedor;
    }

    public List<Proveedor> getLstProveedor() {
        return lstProveedor;
    }

    public void setLstProveedor(List<Proveedor> lstProveedor) {
        this.lstProveedor = lstProveedor;
    }

    public ProveedorBean() {
        proveedor = new Proveedor();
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
//            if (!fc.isPostback()) {
            HttpSession session = (HttpSession) ec.getSession(false);
            Usuario usuario = (Usuario) session.getAttribute("amxUsr");
            if (usuario != null) {
                this.empresa = usuario.getIdEmpresa();
            }
//            }
//            cargarProveedores();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public void cargarProveedores() {
        try {
            this.query = this.em.createQuery("SELECT p FROM Proveedor p WHERE p.baja = false "
                    + "AND p.idEmpresa = :idEmpresa ORDER BY p.nombre", Proveedor.class);
            this.query.setParameter("idEmpresa", this.empresa);
            this.lstProveedor = new ArrayList<>();
            this.lstProveedor = this.query.getResultList();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }

    public List<Proveedor> cargarProveedorss() {
        try {
            this.query = this.em.createQuery("SELECT p FROM Proveedor p WHERE p.baja = false "
                    + "AND p.idEmpresa = :idEmpresa ORDER BY p.nombre", Proveedor.class);
            this.query.setParameter("idEmpresa", this.empresa);
            return this.query.getResultList();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }

        return null;
    }

    public void guardar() {
        if (this.proveedor.getIdProveedor() == null) {
            crear();
        } else {
            actualizar();
        }
        PrimeFaces.current().executeScript("PF('popproveedor').hide();");
    }

    public void nuevo_proveedor() {
        this.proveedor = new Proveedor();
        this.proveedor.setIdEmpresa(this.empresa);
        PrimeFaces current = PrimeFaces.current();
        current.executeScript("PF('popproveedor').show();");
    }

    public void editar_proveedor(Proveedor proveedor) {
        this.proveedor = proveedor;
    }

    public void borrar_proveedor(Proveedor proveedor) {
        try {
            uTx.begin();
            proveedor.setBaja(Boolean.TRUE);
            this.em.merge(proveedor);
            uTx.commit();
            cargarProveedores();
            FacesUtil.addSuccessMessage(null, this.bundle.getString("registro_baja"), "");
        } catch (Exception ee) {
            try {
                uTx.rollback();
                LOG.log(Level.SEVERE, null, ee);
            } catch (IllegalStateException ex) {
                Logger.getLogger(ProveedorBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SecurityException ex) {
                Logger.getLogger(ProveedorBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SystemException ex) {
                Logger.getLogger(ProveedorBean.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }

    private void crear() {
        try {
            uTx.begin();
            if (!is_existe(this.proveedor)) {
                this.proveedor.setBaja(Boolean.FALSE);
                this.em.persist(this.proveedor);
                this.em.flush();
                uTx.commit();
            }

            FacesUtil.addSuccessMessage(null, this.bundle.getString("registro_satisfactorio"), "");
        } catch (Exception ee) {
            try {
                uTx.rollback();
                LOG.log(Level.SEVERE, null, ee);
            } catch (IllegalStateException ex) {
                Logger.getLogger(ProveedorBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SecurityException ex) {
                Logger.getLogger(ProveedorBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SystemException ex) {
                Logger.getLogger(ProveedorBean.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }

    private void actualizar() {
        try {
            uTx.begin();
            this.em.merge(this.proveedor);
            this.em.flush();
            uTx.commit();

            FacesUtil.addSuccessMessage(null, this.bundle.getString("actualizacion_satisfactoria"), "");
        } catch (Exception ee) {
            try {
                uTx.rollback();
                LOG.log(Level.SEVERE, null, ee);
            } catch (IllegalStateException ex) {
                Logger.getLogger(ProveedorBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SecurityException ex) {
                Logger.getLogger(ProveedorBean.class.getName()).log(Level.SEVERE, null, ex);
            } catch (SystemException ex) {
                Logger.getLogger(ProveedorBean.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }

    private Boolean is_existe(Proveedor proveedor) {
        try {
            this.query = this.em.createQuery("SELECT e FROM Proveedor e WHERE e.baja = false "
                    + "AND e.nombre = :nombre AND e.idEmpresa = :idEmpresa", Proveedor.class);
            this.query.setParameter("nombre", proveedor.getNombre().trim());
            this.query.setParameter("idEmpresa", this.empresa);
            return (this.query.getResultList().size() > 0);
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }

        return false;
    }

    public void cargarMarcasProveedor(Proveedor proveedor) {
        try {
            this.proveedor = proveedor;
            this.lstMarcas = marcaBean.cargarMarcass();
            this.lstMarcaSeleccionadas = marcaBean.cargarMarcas(proveedor);
            this.lstMarcasEnBD = marcaBean.cargarMarcas(proveedor);
            this.ordenar_lista();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }
    }

    public List<ProveedorMarca> listarMarcas(List<ProveedorMarca> miLista) {
        List<ProveedorMarca> lstPm = new ArrayList<ProveedorMarca>();
        for (ProveedorMarca pm : miLista) {
            if (!pm.getBaja()) {
                lstPm.add(pm);
            }
        }
        return lstPm;
    }

    public void cargarMarcasProveedor() {
        cargarMarcasProveedor(this.proveedor);
    }

    public void nueva_marca() {
        try {
            this.marcaBean.nuevo_marca();
            PrimeFaces current = PrimeFaces.current();
            current.executeScript("PF('popmarca').show();");
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }
    }

    public void guardar_marca() {
        try {
            PrimeFaces current = PrimeFaces.current();
            this.query = this.em.createQuery("SELECT m FROM Marca m "
                    + "INNER JOIN ProveedorMarca pm ON pm.idMarca = m "
                    + "WHERE pm.baja = false AND pm.idProveedor = :idProveedor", Marca.class);
            this.query.setParameter("idProveedor", this.proveedor);
            
            List<Marca> lstMarcaProveedor = this.query.getResultList();
            List<Marca> lstParaBaja = new ArrayList<>();
            List<Marca> lstParaAgregar = new ArrayList<>();

            /* Se recorre la lista "target" en caso de que no exista el color, se añade a la lista de Guardar */
            for (Marca marca : this.lstMarcaSeleccionadas) {
                if (!lstMarcaProveedor.contains(marca)) {
                    lstParaAgregar.add(marca);
                }
            }

            /* Verificamos si hay elementos que se quitaron */
            /* Se recorre la lista "source" en caso de que no exista el color, se añade a la lista de Baja */
            if(this.lstMarcasEnBD != null){
                for (Marca marca : lstMarcasEnBD) {
                    if (!this.lstMarcaSeleccionadas.contains(marca)) {
                        lstParaBaja.add(marca);
                    }
                }
            }            
            uTx.begin();            
            if (!lstParaBaja.isEmpty()) {
                this.em.createQuery("UPDATE ProveedorMarca pm SET pm.baja = true "
                        + "WHERE pm.idMarca IN :lstParaBaja AND pm.idProveedor = :idProveedor")
                        .setParameter("lstParaBaja", lstParaBaja)
                        .setParameter("idProveedor", this.proveedor)
                        .executeUpdate();
            }

            /**
             * Se añaden las marcas del listado Agregar
             */
            for (Marca m : lstParaAgregar) {
                ProveedorMarca pm = new ProveedorMarca();
                pm.setBaja(Boolean.FALSE);
                pm.setIdMarca(m);
                pm.setIdProveedor(this.proveedor);
                this.em.persist(pm);
            }
            this.em.flush();
            uTx.commit();
            FacesUtil.addSuccessMessage(null, this.bundle.getString("marca_proveedor"), "");
            current.executeScript("PF('popmarcaprov').hide();");
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }
    }
    
    public void agregarContacto() {
        try {
            Contacto contacto = new Contacto();
            contacto.setIdProveedor(this.proveedor);
            this.contactoBean.setContacto(contacto);
            this.contactoBean.setMostrarChecks(false);
            this.contactoBean.cargarContactoExistente(this.proveedor);
            PrimeFaces current = PrimeFaces.current();
            current.executeScript("PF('popcontacto').show();");
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, null, ee);
        }
    }
    
    public void ordenar_lista() {
        Collections.sort(this.lstMarcas, new Comparator<Marca>() {
            @Override
            public int compare(Marca col1, Marca col2){
                if (lstMarcaSeleccionadas.contains(col1) && !lstMarcaSeleccionadas.contains(col2)) {
                    return -1;
                } else if (!lstMarcaSeleccionadas.contains(col1) && lstMarcaSeleccionadas.contains(col2)) {
                    return 1;
                }
                return 0;
            }
        });
    }
}
