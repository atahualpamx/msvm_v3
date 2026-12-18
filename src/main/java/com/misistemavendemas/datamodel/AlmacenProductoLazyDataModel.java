package com.misistemavendemas.datamodel;

import com.misistemavendemas.entities.AlmacenProducto;
import com.misistemavendemas.entities.Empresa;
import com.misistemavendemas.entities.Linea;
import com.misistemavendemas.entities.Marca;
import com.misistemavendemas.entities.Tienda;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import jakarta.faces.context.FacesContext;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import org.primefaces.model.FilterMeta;
import org.primefaces.model.LazyDataModel;
import org.primefaces.model.SortMeta;
import org.primefaces.model.filter.FilterConstraint;
import org.primefaces.util.LocaleUtils;

/**
 *
 * @author UsuarioSG
 */
public class AlmacenProductoLazyDataModel extends LazyDataModel<AlmacenProducto>{
    
    private static final long serialVersionUID = 1L;
    private List<AlmacenProducto> datasource;
    private EntityManager em;
    /**
     (this.marca == null && this.linea == null && (this.modelo == null || this.modelo.equals("")) && (this.tags == null || this.tags.isEmpty())) {
     **/
    private Marca marca;
    private Linea linea;
    private String modelo;
    private Empresa empresa;
    private String color;
    private String talla;
    private Tienda tienda;
    private boolean verOtrasTiendas;
    private List<String> tags;
    private Query query;

    public AlmacenProductoLazyDataModel(EntityManager em, Marca marca, Linea linea, String modelo, String color, String talla, boolean verOtrasTiendas, List<String> tags, 
            Empresa empresa, Tienda tienda) {
        this.em = em;
        this.marca = marca;
        this.linea = linea;
        this.modelo = modelo;
        this.empresa = empresa;
        this.tienda = tienda;
        this.verOtrasTiendas = verOtrasTiendas;
        this.tags = tags;
        this.color = color;
        this.talla = talla;
    }
        
    @Override
    public List<AlmacenProducto> load(int offset, int pageSize, Map<String, SortMeta> sortBy, Map<String, FilterMeta> filterBy) {
        List<AlmacenProducto> productos = new ArrayList<>();
        try {
            String strQuery = "SELECT p FROM AlmacenProducto p "
                    + "WHERE p.baja = false AND p.idAlmacen.idTienda.idEmpresa = :idEmpresa "
                    + "AND p.idAlmacen.idTienda.baja = false "
                    + "AND (:idMarca IS NULL OR p.idProductoColorTipoMaterial.idProducto.idMarca = :idMarca) "
                    + "AND (:idLinea IS NULL OR p.idProductoColorTipoMaterial.idProducto.idLinea = :idLinea) ";
            if (tags != null) {
                if (tags.size() > 0) {
                    int cont = tags.size();
                    strQuery += "AND (";
                    for (String mytag : tags) {
                        strQuery += "p.idProductoColorTipoMaterial.idProducto.descripcion LIKE CONCAT('%', :tag" + (tags.size() - cont) + ", '%') ";
                        cont--;
                        if (cont > 0) {
                            strQuery += " OR ";
                        }
                    }
                    strQuery += ")";
                }
            }

            strQuery += "AND p.idProductoColorTipoMaterial.idProducto.clave LIKE CONCAT('%',:modelo,'%') ";
            strQuery += "AND p.idProductoColorTipoMaterial.idColor.nombre LIKE CONCAT('%',:color,'%') ";
            strQuery += "AND p.idTalla.mex LIKE CONCAT('%',:talla,'%') ";

            if (!this.verOtrasTiendas) {
                strQuery += "AND p.idAlmacen.idTienda = :idTienda ";
            }

            strQuery += "ORDER BY p.idProductoColorTipoMaterial.idProducto.clave, p.idProductoColorTipoMaterial.idProducto.idMarca.nombre, "
                    + "p.idProductoColorTipoMaterial.idColor.nombre, p.idTalla.mex";
            this.query = this.em.createQuery(strQuery, AlmacenProducto.class);
            this.query.setParameter("idEmpresa", this.empresa);
            this.query.setParameter("idMarca", this.marca);
            this.query.setParameter("idLinea", this.linea);
            this.query.setParameter("modelo", this.modelo == null ? "" : this.modelo);
            this.query.setParameter("color", this.color ==  null ? "" : this.color);
            this.query.setParameter("talla", this.talla == null ? "" : this.talla);
            if (tags != null) {
                for (int i = 0; i < tags.size(); i++) {
                    this.query.setParameter("tag" + i, tags.get(i));
                }
            }
            if (!this.verOtrasTiendas) {
                this.query.setParameter("idTienda", this.tienda);
            }

            this.query.setFirstResult(offset);
            this.query.setMaxResults(pageSize);
            productos = this.query.getResultList();
            productos = productos.stream()
                    .filter(x -> filter(FacesContext.getCurrentInstance(), filterBy.values(), x))
                    .collect(Collectors.toList());
        } catch (Exception e) {
            e.printStackTrace();
        }
        return productos;
    }
    
    private boolean filter(FacesContext context, Collection<FilterMeta> filterBy, Object o) {
        boolean matching = true;

        for (FilterMeta filter : filterBy) {
            FilterConstraint constraint = filter.getConstraint();
            Object filterValue = filter.getFilterValue();

            try {
                Object columnValue = String.valueOf(o);
                matching = constraint.isMatching(context, columnValue, filterValue, LocaleUtils.getCurrentLocale());
            }
            catch (Exception e) {
                matching = false;
            }

            if (!matching) {
                break;
            }
        }

        return matching;
    }
    
    @Override
    public int count(Map<String, FilterMeta> map) {
        Query queryc;
        String strQuery = "SELECT Count(p) FROM AlmacenProducto p "
                    + "WHERE p.baja = false "
                    + "AND p.idAlmacen.idTienda.idEmpresa = :idEmpresa "
                    + "AND p.idAlmacen.idTienda.baja = false "
                    + "AND (:idMarca IS NULL OR p.idProductoColorTipoMaterial.idProducto.idMarca = :idMarca) "
                    + "AND (:idLinea IS NULL OR p.idProductoColorTipoMaterial.idProducto.idLinea = :idLinea) ";
            if (tags != null) {
                if (tags.size() > 0) {
                    int cont = tags.size();
                    strQuery += "AND (";
                    for (String mytag : tags) {
                        strQuery += "p.idProductoColorTipoMaterial.idProducto.descripcion LIKE CONCAT('%', :tag" + (tags.size() - cont) + ", '%') ";
                        cont--;
                        if (cont > 0) {
                            strQuery += " OR ";
                        }
                    }
                    strQuery += ")";
                }
            }

            strQuery += "AND p.idProductoColorTipoMaterial.idProducto.clave LIKE CONCAT('%',:modelo,'%') ";
            strQuery += "AND p.idProductoColorTipoMaterial.idColor.nombre LIKE CONCAT('%',:color,'%') ";
            strQuery += "AND p.idTalla.mex LIKE CONCAT('%',:talla,'%') ";

            if (!this.verOtrasTiendas) {
                strQuery += "AND p.idAlmacen.idTienda = :idTienda ";
            }
            
            queryc = this.em.createQuery(strQuery, Integer.class);
            queryc.setParameter("idEmpresa", this.empresa);
            queryc.setParameter("idMarca", this.marca);
            queryc.setParameter("idLinea", this.linea);
            queryc.setParameter("modelo", this.modelo == null ? "" : this.modelo);
            queryc.setParameter("color", this.color ==  null ? "" : this.color);
            queryc.setParameter("talla", this.talla == null ? "" : this.talla);
            if (tags != null) {
                for (int i = 0; i < tags.size(); i++) {
                    queryc.setParameter("tag" + i, tags.get(i));
                }
            }
            if (!this.verOtrasTiendas) {
                queryc.setParameter("idTienda", this.tienda);
            }
        return ((Long) queryc.getSingleResult()).intValue();
    }
}
