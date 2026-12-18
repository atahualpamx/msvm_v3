package com.misistemavendemas.datamodel;

import com.misistemavendemas.entities.Empresa;
import com.misistemavendemas.entities.Linea;
import com.misistemavendemas.entities.Marca;
import com.misistemavendemas.entities.Producto;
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

public class ProductoLazyDataModel extends LazyDataModel<Producto> {

    private static final long serialVersionUID = 1L;
    private List<Producto> datasource;
    private EntityManager em;
    private Empresa empresa;
    private Marca marca;
    private Linea linea;
    private String modelo;
    private boolean soloSinPrecio;
    private List<String> tags;

    public ProductoLazyDataModel(EntityManager em, Empresa empresa, Marca marca, Linea linea, String modelo, boolean soloSinPrecio, List<String> tags) {
        this.em = em;
        this.empresa = empresa;
        this.marca = marca;
        this.linea = linea;
        this.modelo = modelo;
        this.soloSinPrecio = soloSinPrecio;
        this.tags = tags;
    }

    @Override
    public List<Producto> load(int offset, int pageSize, Map<String, SortMeta> sortBy, Map<String, FilterMeta> filterBy) {
        List<Producto> productos = new ArrayList<>();
        try {
            String strQuery = "";
            if (this.soloSinPrecio) {
                strQuery = "SELECT p.* FROM Producto p "
                        + "INNER JOIN Marca m ON m.idMarca = p.idMarca "
                        + "WHERE p.idProducto NOT IN (SELECT pp2.idProducto FROM ProductoPrecio pp2 WHERE pp2.baja = 0) "
                        + "AND p.baja = 0 AND p.idEmpresa = ? AND (? IS NULL OR p.idMarca = ?) AND (? IS NULL OR p.idLinea = ?) ";
                if (tags != null && !tags.isEmpty()) {
                    int cont = tags.size();
                    strQuery += "AND (";
                    for (String mytag : tags) {
                        strQuery += "p.descripcion LIKE CONCAT('%', ?, '%') ";
                        cont--;
                        if (cont > 0) {
                            strQuery += " OR ";
                        }
                    }
                    strQuery += ")";
                }
                strQuery = strQuery.concat(" AND p.clave LIKE CONCAT('%',?,'%') ORDER BY p.clave, m.nombre");
                Query query = em.createNativeQuery(strQuery, Producto.class);
                query.setParameter(1, empresa.getIdEmpresa());
                query.setParameter(2, marca == null ? null : marca.getIdMarca());
                query.setParameter(3, marca == null ? null : marca.getIdMarca());
                query.setParameter(4, linea == null ? null : linea.getIdLinea());
                query.setParameter(5, linea == null ? null : linea.getIdLinea());
                int nTags = (tags == null) ? 0 : tags.size();
                for (int i = 0; i < nTags; i++) {
                    query.setParameter(6 + i, tags.get(i));
                }
                query.setParameter(6 + nTags, modelo == null ? "" : modelo.trim().toUpperCase());

                query.setFirstResult(offset);
                query.setMaxResults(pageSize);
                productos = query.getResultList();

            } else {
                strQuery = "SELECT p FROM Producto p WHERE p.baja = false AND p.idEmpresa = :idEmpresa "
                        + "AND (:idMarca IS NULL OR p.idMarca = :idMarca) AND (:idLinea IS NULL OR p.idLinea = :idLinea) ";
                if (tags != null && !tags.isEmpty()) {
                    int cont = tags.size();
                    strQuery += "AND (";
                    for (String mytag : tags) {
                        strQuery += "p.descripcion LIKE CONCAT('%', :tag" + (tags.size() - cont) + ", '%') ";
                        cont--;
                        if (cont > 0) {
                            strQuery += " OR ";
                        }
                    }
                    strQuery += ")";
                }
                strQuery += "AND p.clave LIKE CONCAT('%',:modelo,'%') ORDER BY p.clave, p.idMarca.nombre";
                Query query = em.createQuery(strQuery, Producto.class);
                query.setParameter("idEmpresa", empresa);
                query.setParameter("idMarca", marca);
                query.setParameter("idLinea", linea);
                query.setParameter("modelo", modelo == null ? "" : modelo);
                if (tags != null) {
                    for (int i = 0; i < tags.size(); i++) {
                        query.setParameter("tag" + i, tags.get(i));
                    }
                }

                query.setFirstResult(offset);
                query.setMaxResults(pageSize);
                productos = query.getResultList();
            }
            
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
        Query query;
        String countQuery = "";
        // Añade las mismas condiciones que en las consultas anteriores...
        if (this.soloSinPrecio) {
            countQuery = "SELECT COUNT(*) FROM Producto p "
                    + "INNER JOIN Marca m ON m.idMarca = p.idMarca "
                    + "WHERE p.idProducto NOT IN (SELECT pp2.idProducto FROM ProductoPrecio pp2 WHERE pp2.baja = 0) "
                    + "AND p.baja = 0 AND p.idEmpresa = ? AND (? IS NULL OR p.idMarca = ?) AND (? IS NULL OR p.idLinea = ?) ";

            if (tags != null && !tags.isEmpty()) {
                int cont = tags.size();
                countQuery += "AND (";
                for (String mytag : tags) {
                    countQuery += "p.descripcion LIKE CONCAT('%', ?, '%') ";
                    cont--;
                    if (cont > 0) {
                        countQuery += " OR ";
                    }
                }
                countQuery += ")";
            }
            countQuery = countQuery.concat(" AND p.clave LIKE CONCAT('%',?,'%')");

            // 2. IMPORTANTE: Se elimina 'Producto.class' para evitar el error de Primary Key null
            query = em.createNativeQuery(countQuery);

            query.setParameter(1, empresa.getIdEmpresa());
            query.setParameter(2, marca == null ? null : marca.getIdMarca());
            query.setParameter(3, marca == null ? null : marca.getIdMarca());
            query.setParameter(4, linea == null ? null : linea.getIdLinea());
            query.setParameter(5, linea == null ? null : linea.getIdLinea());
            int nTags = (tags == null) ? 0 : tags.size();
                for (int i = 0; i < nTags; i++) {
                    query.setParameter(6 + i, tags.get(i));
                }
                query.setParameter(6 + nTags, modelo == null ? "" : modelo.trim().toUpperCase());

            // 3. Manejo genérico del resultado numérico
            return ((Number) query.getSingleResult()).intValue();
        } else {
            countQuery = "SELECT COUNT(p) FROM Producto p WHERE p.baja = false AND p.idEmpresa = :idEmpresa "
                    + "AND (:idMarca IS NULL OR p.idMarca = :idMarca) AND (:idLinea IS NULL OR p.idLinea = :idLinea) ";
            if (tags != null && !tags.isEmpty()) {
                int cont = tags.size();
                countQuery += "AND (";
                for (String mytag : tags) {
                    countQuery += "p.descripcion LIKE CONCAT('%', :tag" + (tags.size() - cont) + ", '%') ";
                    cont--;
                    if (cont > 0) {
                        countQuery += " OR ";
                    }
                }
                countQuery += ")";
            }
            countQuery += "AND p.clave LIKE CONCAT('%',:modelo,'%') ";
            query = em.createQuery(countQuery, Producto.class);
            query.setParameter("idEmpresa", empresa);
            query.setParameter("idMarca", marca);
            query.setParameter("idLinea", linea);
            query.setParameter("modelo", modelo == null ? "" : modelo);
                if (tags != null) {
                    for (int i = 0; i < tags.size(); i++) {
                        query.setParameter("tag" + i, tags.get(i));
                    }
                }
            return ((Long) query.getSingleResult()).intValue();
        }        
    }
}