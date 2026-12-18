package com.misistemavendemas.datamodel;

/**
 *
 * @author AtahualpaCreativo
 */
import com.misistemavendemas.entities.Empresa;
import com.misistemavendemas.entities.Entrada;
import com.misistemavendemas.entities.Proveedor;
import com.misistemavendemas.entities.Tienda;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import org.primefaces.model.FilterMeta;
import org.primefaces.model.LazyDataModel;
import org.primefaces.model.SortMeta;

// Asumiendo que 'Entrada' es tu entidad JPA
public class EntradaLazyDataModel extends LazyDataModel<Entrada> {

    private static final Logger LOG = Logger.getLogger(EntradaLazyDataModel.class.getName());

    private final EntityManager em;
    private List<Entrada> datasource; // Esta lista solo se usará para el rango actual de datos

    // Tus parámetros de filtro preestablecidos (empresa, tienda, fechas)
    private final Empresa idEmpresaParam;
    private final Tienda idTiendaParam;
    private final Proveedor idProveedorParam;
    private final java.util.Date fechaInicioParam;
    private final java.util.Date fechaFinParam;
    private final String baseQueryString;

    public EntradaLazyDataModel(EntityManager em, Empresa idEmpresa, Tienda idTienda, java.util.Date fechaInicio, java.util.Date fechaFin, Proveedor proveedor) {
        this.em = em;
        this.idEmpresaParam = idEmpresa;
        this.idTiendaParam = idTienda;
        this.fechaInicioParam = fechaInicio;
        this.fechaFinParam = fechaFin;
        this.idProveedorParam = proveedor;
        
        this.baseQueryString = "SELECT e FROM Entrada e "
                + "WHERE e.idEmpresa = :idEmpresa AND e.idAlmacen.idTienda = :idTienda "
                + "AND e.fechaRecepcion BETWEEN :fechaDe AND :fechaHasta "
                + "AND (:idProveedor IS NULL OR e.idProveedor = :idProveedor) "
                + "AND e.baja = false";
    }

    @Override
    public Entrada getRowData(String rowKey) {
        if (datasource == null || rowKey == null) {
            return null;
        }
        for (Entrada entrada : datasource) {
            // Asegúrate de que tu entidad 'Entrada' tenga un método getId()
            // o el método que uses para identificar un registro único (ej. ID primario)
            if (entrada.getIdEntrada().toString().equals(rowKey)) {
                return entrada;
            }
        }
        return null;
    }

    @Override
    public String getRowKey(Entrada entrada) {
        // Asegúrate de que tu entidad 'Entrada' tenga un método getId() que retorne algo único
        return entrada.getIdEntrada().toString();
    }

    /**
     * Este método se usa para obtener el conteo total de registros que
     * coinciden con los filtros, sin paginación.
     */
    @Override
    public int count(Map<String, FilterMeta> filterBy) {
        try {
            // Create a count query for the total number of rows
            String countQueryString = "SELECT count(e) FROM Entrada e "
                    + "WHERE e.idEmpresa = :idEmpresa AND e.idAlmacen.idTienda = :idTienda "
                    + "AND e.fechaRecepcion BETWEEN :fechaDe AND :fechaHasta "
                    + "AND (:idProveedor IS NULL OR e.idProveedor = :idProveedor) "
                    + "AND e.baja = false";

            TypedQuery<Long> query = em.createQuery(countQueryString, Long.class);

            // Set the parameters
            query.setParameter("idEmpresa", this.idEmpresaParam)
                    .setParameter("idTienda", this.idTiendaParam)
                    .setParameter("fechaDe", this.fechaInicioParam)
                    .setParameter("fechaHasta", this.fechaFinParam)
                    .setParameter("idProveedor", this.idProveedorParam);

            return query.getSingleResult().intValue();

        } catch (Exception ee) {
            LOG.log(Level.SEVERE, "Error al contar datos en EntradaLazyDataModel: " + ee.getMessage(), ee);
            return 0; // Retorna 0 en caso de error
        }
    }

    /**
     * Este método se usa para cargar la lista de registros paginados, ordenados
     * y filtrados.
     */
    @Override
    public List<Entrada> load(int first, int pageSize, Map<String, SortMeta> sortBy, Map<String, FilterMeta> filterBy) {
        try {
            // Build the base query
            StringBuilder queryBuilder = new StringBuilder(baseQueryString);

            // Add dynamic sorting
            if (sortBy != null && !sortBy.isEmpty()) {
                queryBuilder.append(" ORDER BY ");
                // Iterate over the map to handle multiple sort fields
                int i = 0;
                for (Map.Entry<String, SortMeta> entry : sortBy.entrySet()) {
                    if (i > 0) {
                        queryBuilder.append(", ");
                    }
                    String sortField = entry.getKey();
                    SortMeta sortMeta = entry.getValue();

                    // Append the field name and sort direction
                    queryBuilder.append("e.").append(sortField)
                            .append(" ").append(sortMeta.getOrder().toString());
                    i++;
                }
            } else {
                // Default sort order if no sort field is given
                queryBuilder.append(" ORDER BY e.fechaRecepcion DESC");
            }

            TypedQuery<Entrada> query = em.createQuery(queryBuilder.toString(), Entrada.class);

            // Set the parameters from the constructor
            query.setParameter("idEmpresa", this.idEmpresaParam)
                    .setParameter("idTienda", this.idTiendaParam)
                    .setParameter("fechaDe", this.fechaInicioParam)
                    .setParameter("fechaHasta", this.fechaFinParam)
                    .setParameter("idProveedor", this.idProveedorParam);

            // Set pagination parameters
            query.setFirstResult(first);
            query.setMaxResults(pageSize);

            // It is crucial to set the row count for pagination to work correctly
            setRowCount(count(filterBy));

            // Return the paginated list
            return query.getResultList();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, "Error al cargar datos en EntradaLazyDataModel: " + ee.getMessage(), ee);
            return Collections.emptyList(); // Returns an empty list in case of error
        }
    }
}