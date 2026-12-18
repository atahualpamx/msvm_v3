package com.misistemavendemas.datamodel;

/**
 *
 * @author AtahualpaCreativo
 */
import com.misistemavendemas.entities.EntradaProducto;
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
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Order; // Importar para la ordenación
import org.primefaces.model.FilterMeta;
import org.primefaces.model.LazyDataModel;
import org.primefaces.model.SortMeta;
import org.primefaces.model.SortOrder;

// Asumiendo que 'EntradaProducto' es tu entidad JPA
// Asegúrate de que las entidades relacionadas (ProductoColorTipoMaterial, Producto, Marca, Color, Talla)
// estén correctamente mapeadas y accesibles.

public class EntradaProductoLazyDataModel extends LazyDataModel<EntradaProducto> {

    private static final Logger LOG = Logger.getLogger(EntradaProductoLazyDataModel.class.getName());

    private final EntityManager em;
    private List<EntradaProducto> datasource; // Para mantener la página actual de datos

    // Parámetros fijos para la consulta, pasados en el constructor
    private final Object idEntradaParam;

    public EntradaProductoLazyDataModel(EntityManager em, Object idEntrada) {
        this.em = em;
        this.idEntradaParam = idEntrada;
    }

    @Override
    public EntradaProducto getRowData(String rowKey) {
        if (datasource == null || rowKey == null) {
            return null;
        }
        for (EntradaProducto ep : datasource) {
            // Asume que EntradaProducto tiene un método getId() que devuelve un ID único.
            // Si tu ID es un objeto complejo (e.g., id compuesto), necesitarías ajustar esto.
            if (ep.getIdEntradaProducto().toString().equals(rowKey)) {
                return ep;
            }
        }
        return null;
    }

    @Override
    public String getRowKey(EntradaProducto entradaProducto) {
        // Asume que EntradaProducto tiene un método getId()
        return entradaProducto.getIdEntradaProducto().toString();
    }

    /**
     * Cuenta el total de registros de EntradaProducto que cumplen con los criterios.
     */
    @Override
    public int count(Map<String, FilterMeta> filterBy) {
        try {
            CriteriaBuilder cb = em.getCriteriaBuilder();
            CriteriaQuery<Long> cq = cb.createQuery(Long.class);
            Root<EntradaProducto> epRoot = cq.from(EntradaProducto.class);
            cq.select(cb.count(epRoot));

            List<Predicate> predicates = new ArrayList<>();

            // Filtros preestablecidos (baja = false y idEntrada)
            predicates.add(cb.isFalse(epRoot.get("baja")));
            predicates.add(cb.equal(epRoot.get("idEntrada"), this.idEntradaParam));

            // Añadir filtros dinámicos de la tabla (si se usan filterBy en p:column)
            if (filterBy != null) {
                filterBy.forEach((field, filter) -> {
                    Object filterValue = filter.getFilterValue();
                    if (filterValue != null && !filterValue.toString().isEmpty()) {
                        if (filter.getMatchMode().equals(org.primefaces.model.MatchMode.CONTAINS)) {
                             predicates.add(cb.like(epRoot.get(field), "%" + filterValue.toString() + "%"));
                        } else if (filter.getMatchMode().equals(org.primefaces.model.MatchMode.EXACT)) {
                             predicates.add(cb.equal(epRoot.get(field), filterValue));
                        }
                        // Puedes añadir más casos para otros MatchMode
                    }
                });
            }

            cq.where(predicates.toArray(new Predicate[0]));

            Long countResult = em.createQuery(cq).getSingleResult();
            this.setRowCount(countResult.intValue()); // Actualiza el total de filas para el paginador

            return countResult.intValue();

        } catch (Exception ee) {
            LOG.log(Level.SEVERE, "Error al contar datos en EntradaProductoLazyDataModel: " + ee.getMessage(), ee);
            return 0;
        }
    }

    /**
     * Carga la lista paginada, ordenada y filtrada de EntradaProducto.
     */
    @Override
    public List<EntradaProducto> load(int first, int pageSize, Map<String, SortMeta> sortBy, Map<String, FilterMeta> filterBy) {
        try {
            CriteriaBuilder cb = em.getCriteriaBuilder();
            CriteriaQuery<EntradaProducto> cq = cb.createQuery(EntradaProducto.class);
            Root<EntradaProducto> epRoot = cq.from(EntradaProducto.class);
            cq.select(epRoot);

            List<Predicate> predicates = new ArrayList<>();

            // Filtros preestablecidos (igual que en el método count)
            predicates.add(cb.isFalse(epRoot.get("baja")));
            predicates.add(cb.equal(epRoot.get("idEntrada"), this.idEntradaParam));

            // Añadir filtros dinámicos de la tabla (igual que en el método count)
            if (filterBy != null) {
                filterBy.forEach((field, filter) -> {
                    Object filterValue = filter.getFilterValue();
                    if (filterValue != null && !filterValue.toString().isEmpty()) {
                        if (filter.getMatchMode().equals(org.primefaces.model.MatchMode.CONTAINS)) {
                             predicates.add(cb.like(epRoot.get(field), "%" + filterValue.toString() + "%"));
                        } else if (filter.getMatchMode().equals(org.primefaces.model.MatchMode.EXACT)) {
                             predicates.add(cb.equal(epRoot.get(field), filterValue));
                        }
                    }
                });
            }

            cq.where(predicates.toArray(new Predicate[0]));

            // Aplicar ordenación
            List<Order> orderList = new ArrayList<>();
            if (sortBy != null && !sortBy.isEmpty()) {
                sortBy.forEach((field, sortMeta) -> {
                    if (sortMeta.getOrder().equals(SortOrder.ASCENDING)) {
                        orderList.add(cb.asc(epRoot.get(field)));
                    } else if (sortMeta.getOrder().equals(SortOrder.DESCENDING)) {
                        orderList.add(cb.desc(epRoot.get(field)));
                    }
                });
            } else {
                // Orden predeterminado de tu consulta original
                orderList.add(cb.asc(epRoot.get("idProductoColorTipoMaterial").get("idProducto").get("idMarca").get("nombre")));
                orderList.add(cb.asc(epRoot.get("idProductoColorTipoMaterial").get("idProducto").get("clave")));
                orderList.add(cb.asc(epRoot.get("idProductoColorTipoMaterial").get("idColor").get("nombre")));
                orderList.add(cb.asc(epRoot.get("idTalla").get("idTipoTalla")));
                orderList.add(cb.asc(epRoot.get("idTalla").get("mex")));
            }
            cq.orderBy(orderList);

            TypedQuery<EntradaProducto> query = em.createQuery(cq);
            query.setFirstResult(first);
            query.setMaxResults(pageSize);

            datasource = query.getResultList();
            return datasource;

        } catch (Exception ee) {
            LOG.log(Level.SEVERE, "Error al cargar datos en EntradaProductoLazyDataModel: " + ee.getMessage(), ee);
            return Collections.emptyList();
        }
    }
}
