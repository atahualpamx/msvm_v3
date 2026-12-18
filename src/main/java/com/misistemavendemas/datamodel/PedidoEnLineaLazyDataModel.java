package com.misistemavendemas.datamodel;

import com.misistemavendemas.entities.Empresa;
import com.misistemavendemas.entities.PedidoEnLinea;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Date;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import jakarta.persistence.TypedQuery;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.primefaces.model.FilterMeta;
import org.primefaces.model.LazyDataModel;
import org.primefaces.model.SortMeta;

public class PedidoEnLineaLazyDataModel extends LazyDataModel<PedidoEnLinea> {
    private final EntityManager em;
    private final Empresa empresa;
    private final List<Date> lstRango;

    public PedidoEnLineaLazyDataModel(EntityManager em, Empresa empresa, List<Date> lstRango) {
        this.em = em;
        this.empresa = empresa;
        this.lstRango = lstRango;
    }
    
    @Override
    public List<PedidoEnLinea> load(int first, int pageSize, Map<String, SortMeta> sortBy, Map<String, FilterMeta> filterBy) {
        try {
            Query countQuery = em.createQuery("SELECT COUNT(p) FROM PedidoEnLinea p "
                    + "WHERE p.idEmpresa = :empresa AND p.fechaPedido BETWEEN :fechaIni AND :fechaFin");
            countQuery.setParameter("empresa", this.empresa)
                    .setParameter("fechaIni", this.lstRango.get(0))
                    .setParameter("fechaFin", this.lstRango.get(1));
            // The count is a single value, so we use getSingleResult
            long rowCount = (Long) countQuery.getSingleResult();
            this.setRowCount((int) rowCount);
            // Data query to fetch a specific page of results
            TypedQuery<PedidoEnLinea> dataQuery = em.createQuery("SELECT p FROM PedidoEnLinea p "
                    + "WHERE p.idEmpresa = :empresa AND p.fechaPedido BETWEEN :fechaIni AND :fechaFin "
                    + "ORDER BY p.fechaPedido DESC", PedidoEnLinea.class);
                dataQuery.setParameter("empresa", this.empresa)
                        .setParameter("fechaIni", this.lstRango.get(0))
                        .setParameter("fechaFin", this.lstRango.get(1));
            dataQuery.setFirstResult(first);
            dataQuery.setMaxResults(pageSize);
            List<PedidoEnLinea> results = dataQuery.getResultList();

            return results;
        } catch (Exception e) {
            System.err.println("Error loading lazy data: " + e.getMessage());
            return Collections.emptyList();
        }
    }
    
    @Override
    public int getRowCount() {
        return super.getRowCount();
    }

    @Override
    public PedidoEnLinea getRowData(String rowKey) {
        for (PedidoEnLinea v : getWrappedData()) {
            if (String.valueOf(v.getIdPedidoEnLinea()).equals(rowKey)) {
                return v;
            }
        }
        return null;
    }

    @Override
    public int count(Map<String, FilterMeta> filterBy) {
        try {
            // Create a CriteriaBuilder and CriteriaQuery for the count
            CriteriaBuilder cb = em.getCriteriaBuilder();
            CriteriaQuery<Long> cq = cb.createQuery(Long.class);
            Root<PedidoEnLinea> root = cq.from(PedidoEnLinea.class);

            // Your base query conditions
            List<Predicate> predicates = new ArrayList<>();
//            predicates.add(cb.isFalse(root.get("leido")));
//            predicates.add(cb.isTrue(root.get("idVenta").get("compraFinalizada")));

            // Add a condition for idTienda if it's not null
            if (this.empresa != null) {
                predicates.add(cb.equal(root.get("idEmpresa"), this.empresa));
            }

            // Add a condition for idEmpresa
//            predicates.add(cb.equal(root.get("idVenta").get("idTienda").get("idEmpresa"), this.empresa));

            

            // Handle filtering based on the filterBy map
            // This is crucial for lazy loading with filtering
            for (Map.Entry<String, FilterMeta> filter : filterBy.entrySet()) {
                String filterField = filter.getKey();
                Object filterValue = filter.getValue().getFilterValue();

                if (filterValue == null) {
                    continue; // Skip if there's no filter value
                }
            }

            // Combine all predicates and set them as the WHERE clause
            cq.where(predicates.toArray(new Predicate[0]));

            // Select the count and get the result
            cq.select(cb.count(root));

            // Return the total count
            return em.createQuery(cq).getSingleResult().intValue();

        } catch (Exception e) {
            // Log the error and return 0
            // LOG.log(Level.SEVERE, "Error counting ventas: " + e.getMessage());
            return 0;
        }
    }
}