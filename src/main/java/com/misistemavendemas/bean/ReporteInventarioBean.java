package com.misistemavendemas.bean;

import com.misistemavendemas.dto.StockCriticoDTO;
import com.misistemavendemas.entities.Almacen;
import com.misistemavendemas.entities.Empresa;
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
@Named("reporteInventarioBean")
public class ReporteInventarioBean implements Serializable {

    @PersistenceContext(unitName = "amx-corePU")
    private EntityManager em;

    private static final Logger LOG = Logger.getLogger(ReporteInventarioBean.class.getCanonicalName());

    private Empresa empresa;
    private Almacen almacenSeleccionado;
    private String estatusStock = "TODOS";
    private List<Almacen> lstAlmacenes;
    private List<StockCriticoDTO> lstStockCritico;

    @PostConstruct
    public void init() {
        try {
            Usuario usuario = (Usuario) FacesContext.getCurrentInstance().getExternalContext().getSessionMap().get("amxUsr");
            if (usuario != null) {
                this.empresa = usuario.getIdEmpresa();
                this.lstAlmacenes = em.createQuery("SELECT a FROM Almacen a WHERE a.idTienda.idEmpresa = :empresa AND a.baja = false", Almacen.class)
                        .setParameter("empresa", this.empresa)
                        .getResultList();
            }
            this.lstStockCritico = new ArrayList<>();
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error al inicializar ReporteInventarioBean", e);
        }
    }

   public void consultarInventarioCritico() {
    try {
        StringBuilder jpql = new StringBuilder();
        jpql.append("SELECT new com.misistemavendemas.dto.StockCriticoDTO( ");
        jpql.append("   a.nombre, p.clave, m.nombre, c.nombre, t.mex, ");
        jpql.append("   CAST(ap.cantidadMinima AS double), ");
        jpql.append("   CAST(ap.existencia AS double), ");
        jpql.append("   CAST(ap.cantidadMaxima AS double), ");
        jpql.append("   CASE ");
        jpql.append("       WHEN ap.existencia <= ap.cantidadMinima THEN 'BAJO MINIMO' ");
        jpql.append("       WHEN ap.existencia >= ap.cantidadMaxima THEN 'SOBRE-STOCK' ");
        jpql.append("       ELSE 'NORMAL' ");
        jpql.append("   END ");
        jpql.append(") ");
        jpql.append("FROM AlmacenProducto ap ");
        jpql.append("JOIN ap.idAlmacen a ");
        jpql.append("JOIN ap.idProductoColorTipoMaterial pctm ");
        jpql.append("JOIN pctm.idProducto p ");
        jpql.append("JOIN p.idMarca m ");
        jpql.append("JOIN pctm.idColor c ");
        jpql.append("JOIN ap.idTalla t ");
        jpql.append("WHERE p.idEmpresa = :empresa AND ap.baja = false ");

        if (almacenSeleccionado != null) {
            jpql.append("AND ap.idAlmacen = :almacen ");
        }

        if ("BAJO_MINIMO".equals(estatusStock)) {
            jpql.append("AND ap.existencia <= ap.cantidadMinima ");
        } else if ("SOBRE_STOCK".equals(estatusStock)) {
            jpql.append("AND ap.existencia >= ap.cantidadMaxima ");
        }

        Query q = em.createQuery(jpql.toString());
        q.setParameter("empresa", empresa);

        if (almacenSeleccionado != null) {
            q.setParameter("almacen", almacenSeleccionado);
        }

        // JPQL mapea directamente a la lista de DTOs sin necesidad de iterar Object[]
        this.lstStockCritico = q.getResultList();

    } catch (Exception e) {
        LOG.log(Level.SEVERE, "Error al consultar inventario crítico", e);
    }
}

    // Getters y Setters...
    public Almacen getAlmacenSeleccionado() { return almacenSeleccionado; }
    public void setAlmacenSeleccionado(Almacen almacenSeleccionado) { this.almacenSeleccionado = almacenSeleccionado; }
    public String getEstatusStock() { return estatusStock; }
    public void setEstatusStock(String estatusStock) { this.estatusStock = estatusStock; }
    public List<Almacen> getLstAlmacenes() { return lstAlmacenes; }
    public List<StockCriticoDTO> getLstStockCritico() { return lstStockCritico; }
}