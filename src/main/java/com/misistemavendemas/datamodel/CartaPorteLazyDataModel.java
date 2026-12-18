package com.misistemavendemas.datamodel;

import com.misistemavendemas.entities.CartaPorte;
import org.primefaces.model.FilterMeta;
import org.primefaces.model.LazyDataModel;
import org.primefaces.model.SortMeta;
import org.primefaces.model.filter.FilterConstraint;
import org.primefaces.util.LocaleUtils;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import jakarta.faces.context.FacesContext;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;

/**
 *
 * @author UsuarioSG
 */
public class CartaPorteLazyDataModel extends LazyDataModel<CartaPorte> {
    private static final long serialVersionUID = 1L;
    private EntityManager em;

    public CartaPorteLazyDataModel(EntityManager em){
        this.em = em;
    }

    @Override
    public List<CartaPorte> load(int offset, int pageSize, Map<String, SortMeta> sortBy, Map<String, FilterMeta> filterBy) {
        List<CartaPorte> portes = new ArrayList<>();
        FilterMeta descFilter = filterBy.get("descripcion");
        String searchKeyword = (descFilter != null && descFilter.getFilterValue() != null) 
                            ? descFilter.getFilterValue().toString() : null;
        try {
            String strQuery = "SELECT c FROM CartaPorte c ";
            String whereClause = "WHERE 1=1 ";
            if (searchKeyword != null && !searchKeyword.isEmpty()) {
                whereClause += "AND c.descripcion LIKE :searchKeyword ";
            }
            strQuery += whereClause + " ORDER BY c.descripcion";
            Query query = em.createQuery(strQuery, CartaPorte.class);
            if (searchKeyword != null && !searchKeyword.isEmpty()) {
                query.setParameter("searchKeyword", "%" + searchKeyword + "%");
            }
            query.setFirstResult(0);
            query.setMaxResults(pageSize);
            portes = query.getResultList();
            
            setRowCount(portes.size());
        } catch (Exception e) {
            e.printStackTrace();
            setRowCount(0);
        }
        return portes;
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
        // **Paso 1: Determinar el filtro de búsqueda**
        FilterMeta descFilter = map.get("descripcion");
        String searchKeyword = (descFilter != null && descFilter.getFilterValue() != null) 
                                ? descFilter.getFilterValue().toString() : null;

        // **Paso 2: Construir la JPQL de conteo**
        String countQuery = "SELECT COUNT(c) FROM CartaPorte c ";
        String whereClause = "WHERE 1=1 ";

        if (searchKeyword != null && !searchKeyword.isEmpty()) {
            whereClause += "AND c.descripcion LIKE :searchKeyword ";
        }

        countQuery += whereClause;

        Query query = em.createQuery(countQuery);

        // **Paso 3: Asignar el parámetro**
        if (searchKeyword != null && !searchKeyword.isEmpty()) {
            query.setParameter("searchKeyword", "%" + searchKeyword + "%");
        }

        return ((Long) query.getSingleResult()).intValue();
    }
}
