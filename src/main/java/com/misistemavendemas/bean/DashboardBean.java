package com.misistemavendemas.bean;

import com.misistemavendemas.entities.AlmacenProducto;
import com.misistemavendemas.entities.EmpleadoTienda;
import com.misistemavendemas.entities.Tienda;
import com.misistemavendemas.entities.Usuario;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import jakarta.annotation.PostConstruct;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;

@ViewScoped
@Named("dashboardBean")
public class DashboardBean implements Serializable {

    @PersistenceContext(unitName = "amx-corePU")
    private EntityManager em;

    private static final Logger LOG = Logger.getLogger(DashboardBean.class.getCanonicalName());

    private Tienda tienda;
    private int totalProductosCriticos = 0;
    private List<AlmacenProducto> lstProductosCriticos;

    @PostConstruct
    public void init() {
        try {
            this.lstProductosCriticos = new ArrayList<>();
            Usuario usuario = (Usuario) FacesContext.getCurrentInstance().getExternalContext().getSessionMap().get("amxUsr");
            if (usuario != null) {
                Query query = this.em.createQuery("SELECT t FROM EmpleadoTienda t WHERE t.idEmpleado = :empleado "
                        + "AND t.baja = false", EmpleadoTienda.class);
                query.setParameter("empleado", usuario.getIdEmpleado());
                EmpleadoTienda ti = (EmpleadoTienda) query.setMaxResults(1).getSingleResult();                
                this.tienda = ti.getIdTienda();
                contarProductosCriticos();
            }
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error al inicializar DashboardBean", e);
        }
    }

    public void contarProductosCriticos() {
        try {
            if (tienda != null) {
                Long count = em.createQuery("SELECT COUNT(ap) FROM AlmacenProducto ap "
                        + "WHERE ap.idAlmacen.idTienda = :tienda "
                        + "AND ap.baja = false AND ap.cantidadMinima IS NOT NULL "
                        + "AND ap.existencia <= ap.cantidadMinima", Long.class)
                        .setParameter("tienda", this.tienda)
                        .getSingleResult();
                this.totalProductosCriticos = count != null ? count.intValue() : 0;
            }
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error al contar productos en stock crítico", e);
        }
    }

    public void consultarProductosCriticos() {
        try {
            if (tienda != null) {
                this.lstProductosCriticos = em.createQuery("SELECT ap FROM AlmacenProducto ap "
                        + "JOIN FETCH ap.idAlmacen a "
                        + "JOIN FETCH ap.idProductoColorTipoMaterial pctm "
                        + "JOIN FETCH pctm.idProducto p "
                        + "JOIN FETCH ap.idTalla t "
                        + "WHERE a.idTienda = :tienda "
                        + "AND ap.baja = false AND ap.cantidadMinima IS NOT NULL "
                        + "AND ap.existencia <= ap.cantidadMinima "
                        + "ORDER BY ap.existencia ASC", AlmacenProducto.class)
                        .setParameter("tienda", tienda)
                        .getResultList();
            } else {
                this.lstProductosCriticos = new ArrayList<>();
            }
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error al consultar lista de productos en stock crítico", e);
        }
    }

    // Getters y Setters...
    public int getTotalProductosCriticos() { return totalProductosCriticos; }
    public List<AlmacenProducto> getLstProductosCriticos() { return lstProductosCriticos; }
}