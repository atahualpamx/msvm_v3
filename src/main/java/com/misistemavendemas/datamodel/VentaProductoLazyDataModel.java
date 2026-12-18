package com.misistemavendemas.datamodel;

import com.misistemavendemas.entities.Empresa;
import com.misistemavendemas.entities.Tienda;
import com.misistemavendemas.entities.VentaProducto;
import org.primefaces.model.FilterMeta;
import org.primefaces.model.LazyDataModel;
import org.primefaces.model.SortMeta;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import jakarta.persistence.TypedQuery;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Root;

public class VentaProductoLazyDataModel extends LazyDataModel<VentaProducto> {

    private final EntityManager em;
    private final Empresa empresa;
    private final Tienda tienda;
    private final List<Date> lstRango;

    public VentaProductoLazyDataModel(EntityManager em, Empresa empresa, Tienda tienda, List<Date> lstRango) {
        this.em = em;
        this.empresa = empresa;
        this.tienda = tienda;
        this.lstRango = lstRango;
    }

    @Override
    public List<VentaProducto> load(int first, int pageSize, Map<String, SortMeta> sortBy, Map<String, FilterMeta> filterBy) {
        try {
            SimpleDateFormat sdf1 = new SimpleDateFormat("yyyy-MM-dd");
            SimpleDateFormat sdf2 = new SimpleDateFormat("yyyy-MM-dd HH:mm");
            Date fecha1 = sdf2.parse(sdf1.format(this.lstRango.get(0)).concat(" ").concat("00:00"));
            Date fecha2 = sdf2.parse(sdf1.format(this.lstRango.get(1)).concat(" ").concat("23:59"));

            // Count query to determine total number of rows
            Query countQuery = em.createQuery("SELECT COUNT(v) FROM VentaProducto v WHERE v.baja = false AND v.idVenta.compraFinalizada = true AND (:idTienda IS NULL OR v.idVenta.idCajaCorte.idCaja.idTienda = :idTienda) "
                    + "AND v.idVenta.baja = false AND v.idVenta.idTienda.idEmpresa = :idEmpresa "
                    + "AND v.idVenta.fechaVenta BETWEEN :fecha1 AND :fecha2");

            countQuery.setParameter("idEmpresa", this.empresa);
            countQuery.setParameter("fecha1", fecha1);
            countQuery.setParameter("fecha2", fecha2);
            countQuery.setParameter("idTienda", this.tienda);

            // The count is a single value, so we use getSingleResult
            long rowCount = (Long) countQuery.getSingleResult();
            this.setRowCount((int) rowCount);

            // Data query to fetch a specific page of results
            TypedQuery<VentaProducto> dataQuery = em.createQuery("SELECT v FROM VentaProducto v WHERE v.baja = false AND v.idVenta.compraFinalizada = true AND (:idTienda IS NULL OR v.idVenta.idCajaCorte.idCaja.idTienda = :idTienda) "
                    + "AND v.idVenta.baja = false AND v.idVenta.idTienda.idEmpresa = :idEmpresa "
                    + "AND v.idVenta.fechaVenta BETWEEN :fecha1 AND :fecha2", VentaProducto.class);

            dataQuery.setParameter("idEmpresa", this.empresa);
            dataQuery.setParameter("fecha1", fecha1);
            dataQuery.setParameter("fecha2", fecha2);
            dataQuery.setParameter("idTienda", this.tienda);

            dataQuery.setFirstResult(first);
            dataQuery.setMaxResults(pageSize);

            List<VentaProducto> results = dataQuery.getResultList();

            return results;

        } catch (Exception e) {
            // Log the exception appropriately
            System.err.println("Error loading lazy data: " + e.getMessage());
            return Collections.emptyList();
        }
    }

    @Override
    public int getRowCount() {
        return super.getRowCount();
    }

    @Override
    public VentaProducto getRowData(String rowKey) {
        // Find the object by its key. This method is used for selection.
        for (VentaProducto v : getWrappedData()) {
            if (String.valueOf(v.getIdVentaProducto()).equals(rowKey)) {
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
        Root<VentaProducto> root = cq.from(VentaProducto.class);

        // Your base query conditions
        List<Predicate> predicates = new ArrayList<>();
        predicates.add(cb.isFalse(root.get("baja")));
        predicates.add(cb.isTrue(root.get("idVenta").get("compraFinalizada")));

        // Add a condition for idTienda if it's not null
        if (this.tienda != null) {
            predicates.add(cb.equal(root.get("idVenta").get("idCajaCorte").get("idCaja").get("idTienda"), this.tienda));
        }

        // Add a condition for idEmpresa
        predicates.add(cb.equal(root.get("idVenta").get("idTienda").get("idEmpresa"), this.empresa));

        // Add a condition for the date range
        // Assuming fecha1 and fecha2 are set in the bean (or a similar way)
        // You'll need to define how to get these dates here.
        SimpleDateFormat sdf1 = new SimpleDateFormat("yyyy-MM-dd");
        SimpleDateFormat sdf2 = new SimpleDateFormat("yyyy-MM-dd HH:mm");
        Date fecha1 = sdf2.parse(sdf1.format(this.lstRango.get(0)).concat(" ").concat("00:00"));
        Date fecha2 = sdf2.parse(sdf1.format(this.lstRango.get(1)).concat(" ").concat("23:59"));
        predicates.add(cb.between(root.get("idVenta").get("fechaVenta"), fecha1, fecha2));


        // Handle filtering based on the filterBy map
        // This is crucial for lazy loading with filtering
        for (Map.Entry<String, FilterMeta> filter : filterBy.entrySet()) {
            String filterField = filter.getKey();
            Object filterValue = filter.getValue().getFilterValue();
            
            if (filterValue == null) {
                continue; // Skip if there's no filter value
            }
            
            // Example for a String field using 'LIKE' with 'contains'
            if ("idVenta.nombreCliente".equals(filterField)) {
                predicates.add(cb.like(cb.lower(root.get("idVenta").get("nombreCliente")), "%" + filterValue.toString().toLowerCase() + "%"));
            } 
            // Add more conditions for other filterable columns
            // For example, an exact match for a numeric field
            else if ("idVenta.id".equals(filterField)) {
                predicates.add(cb.equal(root.get("idVenta").get("id"), filterValue));
            }
            // You can add logic for other fields and different match modes (e.g., startsWith, endsWith)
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