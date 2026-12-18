package com.misistemavendemas.datamodel;

import com.misistemavendemas.entities.Empresa;
import com.misistemavendemas.entities.MensajeContacto;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;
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

/**
 *
 * @author UsuarioSG
 */
public class MensajeContactoLazyDataModel extends LazyDataModel<MensajeContacto>{
    private final EntityManager em;
    private final Empresa empresa;
    private final Date fechaInicial;
    private final Date fechaFinal;

    public MensajeContactoLazyDataModel(EntityManager em, Empresa empresa, Date fechaInicial, Date fechaFinal) {
        this.em = em;
        this.empresa = empresa;
        this.fechaInicial = fechaInicial;
        this.fechaFinal = fechaFinal;
    }

    @Override
    public List<MensajeContacto> load(int first, int pageSize, Map<String, SortMeta> sortBy, Map<String, FilterMeta> filterBy) {
        try {
            Query countQuery = em.createQuery("SELECT COUNT(m) FROM MensajeContacto m WHERE m.idEmpresa = :idEmpresa "
                    + "AND m.fechaCreacion BETWEEN :fechaIni AND :fechaFin");
            countQuery.setParameter("idEmpresa", this.empresa)
                    .setParameter("fechaIni", this.fechaInicial)
                    .setParameter("fechaFin", this.fechaFinal);
            // The count is a single value, so we use getSingleResult
            long rowCount = (Long) countQuery.getSingleResult();
            this.setRowCount((int) rowCount);
            // Data query to fetch a specific page of results
            TypedQuery<MensajeContacto> dataQuery = em.createQuery("SELECT m FROM MensajeContacto m WHERE m.idEmpresa = :idEmpresa " +
                                                    "AND m.fechaCreacion BETWEEN :fechaIni AND :fechaFin " +
                                                    "ORDER BY m.fechaCreacion DESC, m.leido DESC", MensajeContacto.class);
            dataQuery.setParameter("idEmpresa", this.empresa) 
                    .setParameter("fechaIni", this.fechaInicial)
                    .setParameter("fechaFin", this.fechaFinal);
            dataQuery.setFirstResult(first);
            dataQuery.setMaxResults(pageSize);
            List<MensajeContacto> results = dataQuery.getResultList();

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
    public MensajeContacto getRowData(String rowKey) {
        for (MensajeContacto v : getWrappedData()) {
            if (String.valueOf(v.getIdMensajeContacto()).equals(rowKey)) {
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
            Root<MensajeContacto> root = cq.from(MensajeContacto.class);

            // Your base query conditions
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.isFalse(root.get("leido")));
            predicates.add(cb.isTrue(root.get("idVenta").get("compraFinalizada")));

            // Add a condition for idTienda if it's not null
            if (this.empresa != null) {
                predicates.add(cb.equal(root.get("idEmpresa"), this.empresa));
            }

            // Add a condition for idEmpresa
            predicates.add(cb.equal(root.get("idVenta").get("idTienda").get("idEmpresa"), this.empresa));

            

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
