package com.misistemavendemas.datamodel;

import com.misistemavendemas.entities.Almacen;
import com.misistemavendemas.entities.AlmacenProducto;
import com.misistemavendemas.entities.ProductoColorTipoMaterial;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.From;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Order;
import jakarta.persistence.criteria.Join; // Necesario para DISTINCT en relaciones
import jakarta.persistence.criteria.Path;
import org.primefaces.model.FilterMeta;
import org.primefaces.model.LazyDataModel;
import org.primefaces.model.SortMeta;
import org.primefaces.model.SortOrder;

public class ProductoColorTipoMaterialLazyDataModel extends LazyDataModel<ProductoColorTipoMaterial> {

    private static final Logger LOG = Logger.getLogger(ProductoColorTipoMaterialLazyDataModel.class.getName());

    private final EntityManager em;
    private List<ProductoColorTipoMaterial> datasource; // Para mantener la página actual de datos
    private final Almacen almacenParam;

    public ProductoColorTipoMaterialLazyDataModel(EntityManager em, Almacen almacen) {
        this.em = em;
        this.almacenParam = almacen;
    }

    @Override
    public ProductoColorTipoMaterial getRowData(String rowKey) {
        if (datasource == null || rowKey == null) {
            return null;
        }
        for (ProductoColorTipoMaterial pctm : datasource) {
            // Asume que ProductoColorTipoMaterial tiene un método getId() que devuelve un ID único.
            if (pctm.getIdProductoColorTipoMaterial().toString().equals(rowKey)) {
                return pctm;
            }
        }
        return null;
    }

    @Override
    public String getRowKey(ProductoColorTipoMaterial pctm) {
        // Asume que ProductoColorTipoMaterial tiene un método getId()
        return pctm.getIdProductoColorTipoMaterial().toString();
    }

    private <T> Path<T> getNestedPath(From<?, ?> from, String field) { // Changed Root<?> to From<?, ?>
        String[] properties = field.split("\\.");
        Path<?> path = from; // Start from the provided From object
        for (String prop : properties) {
            path = path.get(prop);
        }
        return (Path<T>) path;
    }
    
     public int count(Map<String, FilterMeta> filterBy) {
        try {
            CriteriaBuilder cb = em.getCriteriaBuilder();
            CriteriaQuery<Long> cq = cb.createQuery(Long.class);
            Root<AlmacenProducto> apRoot = cq.from(AlmacenProducto.class);
            // La unión debe ser para poder acceder a las propiedades de ProductoColorTipoMaterial
            Join<AlmacenProducto, ProductoColorTipoMaterial> pctmJoin = apRoot.join("idProductoColorTipoMaterial");
            
            cq.select(cb.countDistinct(pctmJoin));

            List<Predicate> predicates = new ArrayList<>();

            predicates.add(cb.isFalse(apRoot.get("baja")));
            predicates.add(cb.equal(apRoot.get("idAlmacen"), this.almacenParam));

            if (filterBy != null) {
                filterBy.forEach((field, filter) -> {
                    Object filterValue = filter.getFilterValue();
                    if (filterValue != null && !filterValue.toString().isEmpty()) {
                        Path<String> targetPath; // Para propiedades de texto
                        
                        // Si el campo de filtro es de ProductoColorTipoMaterial o sus relaciones:
                        // Asegúrate de que los 'field' coincidan con los nombres de tus propiedades JPA
                        // Por ejemplo, "idProducto.idMarca.nombre"
                        targetPath = getNestedPath(pctmJoin, field); // Usa pctmJoin como punto de partida
                        
                        // Manejar el toUpperCase() para búsqueda case-insensitive si es necesario
                        // y el matchMode
                        String filterString = filterValue.toString().toUpperCase(); // Convertir el valor de filtro a mayúsculas

                        switch (filter.getMatchMode()) {
                            case STARTS_WITH:
                                predicates.add(cb.like(cb.upper(targetPath), filterString + "%"));
                                break;
                            case ENDS_WITH:
                                predicates.add(cb.like(cb.upper(targetPath), "%" + filterString));
                                break;
                            case CONTAINS:
                                predicates.add(cb.like(cb.upper(targetPath), "%" + filterString + "%"));
                                break;
                            case EXACT:
                                predicates.add(cb.equal(cb.upper(targetPath), filterString));
                                break;
                            // Agrega otros MatchMode si los usas
                            default:
                                LOG.log(Level.WARNING, "MatchMode no soportado para filtrado: {0}", filter.getMatchMode());
                                break;
                        }
                    }
                });
            }

            cq.where(predicates.toArray(new Predicate[0]));

            Long countResult = em.createQuery(cq).getSingleResult();
            this.setRowCount(countResult.intValue()); 

            return countResult.intValue();

        } catch (Exception ee) {
            LOG.log(Level.SEVERE, "Error al contar datos en ProductoColorTipoMaterialLazyDataModel: " + ee.getMessage(), ee);
            return 0;
        }
    }

    @Override
    public List<ProductoColorTipoMaterial> load(int first, int pageSize, Map<String, SortMeta> sortBy, Map<String, FilterMeta> filterBy) {
        try {
            CriteriaBuilder cb = em.getCriteriaBuilder();
            CriteriaQuery<ProductoColorTipoMaterial> cq = cb.createQuery(ProductoColorTipoMaterial.class);
            Root<AlmacenProducto> apRoot = cq.from(AlmacenProducto.class);
            Join<AlmacenProducto, ProductoColorTipoMaterial> pctmJoin = apRoot.join("idProductoColorTipoMaterial");
            cq.select(pctmJoin).distinct(true);

            List<Predicate> predicates = new ArrayList<>();

            predicates.add(cb.isFalse(apRoot.get("baja")));
            predicates.add(cb.equal(apRoot.get("idAlmacen"), this.almacenParam));

            // Filtrado (misma lógica que en count)
            if (filterBy != null) {
                filterBy.forEach((field, filter) -> {
                    Object filterValue = filter.getFilterValue();
                    if (filterValue != null && !filterValue.toString().isEmpty()) {
                        Path<String> targetPath;
                        targetPath = getNestedPath(pctmJoin, field);

                        String filterString = filterValue.toString().toUpperCase();

                        switch (filter.getMatchMode()) {
                            case STARTS_WITH:
                                predicates.add(cb.like(cb.upper(targetPath), filterString + "%"));
                                break;
                            case ENDS_WITH:
                                predicates.add(cb.like(cb.upper(targetPath), "%" + filterString));
                                break;
                            case CONTAINS:
                                predicates.add(cb.like(cb.upper(targetPath), "%" + filterString + "%"));
                                break;
                            case EXACT:
                                predicates.add(cb.equal(cb.upper(targetPath), filterString));
                                break;
                            default:
                                // Ya se registró una advertencia en count si el MatchMode no es compatible
                                break;
                        }
                    }
                });
            }

            cq.where(predicates.toArray(new Predicate[0]));

            // Aplicar ordenación
            List<Order> orderList = new ArrayList<>();
            if (sortBy != null && !sortBy.isEmpty()) {
                sortBy.forEach((field, sortMeta) -> {
                    Path<?> sortPath = getNestedPath(pctmJoin, field); // Usar getNestedPath para ordenación
                    if (sortMeta.getOrder().equals(SortOrder.ASCENDING)) {
                        orderList.add(cb.asc(sortPath));
                    } else if (sortMeta.getOrder().equals(SortOrder.DESCENDING)) {
                        orderList.add(cb.desc(sortPath));
                    }
                });
            } else {
                // Orden predeterminado de tu consulta original
                orderList.add(cb.asc(getNestedPath(pctmJoin, "idProducto.idMarca.nombre")));
                orderList.add(cb.asc(getNestedPath(pctmJoin, "idProducto.clave")));
                orderList.add(cb.asc(getNestedPath(pctmJoin, "idTipoMaterial.nombre")));
                orderList.add(cb.asc(getNestedPath(pctmJoin, "idColor.nombre")));
            }
            cq.orderBy(orderList);

            TypedQuery<ProductoColorTipoMaterial> query = em.createQuery(cq);
            query.setFirstResult(first);
            query.setMaxResults(pageSize);

            datasource = query.getResultList();
            return datasource;

        } catch (Exception ee) {
            LOG.log(Level.SEVERE, "Error al cargar datos en ProductoColorTipoMaterialLazyDataModel: " + ee.getMessage(), ee);
            return Collections.emptyList();
        }
    }
}