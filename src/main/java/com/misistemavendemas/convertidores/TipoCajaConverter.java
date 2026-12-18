/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package com.misistemavendemas.convertidores;

import jakarta.faces.application.FacesMessage;
import jakarta.faces.component.UIComponent;
import jakarta.faces.context.FacesContext;
import jakarta.faces.convert.Converter;
import jakarta.faces.convert.ConverterException;
import jakarta.faces.convert.FacesConverter;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import com.misistemavendemas.entities.TipoCaja;
import com.misistemavendemas.util.EntityUtil;

/**
 *
 * @author ATahualpa
 */
@FacesConverter(value = "tipoCajaConverter")
public class TipoCajaConverter extends EntityUtil implements Converter {
    
    @Override
    public Object getAsObject(FacesContext context, UIComponent component, String value) {
        if(value != null && value.trim().length() > 0) {
            try {
               EntityManager em = getEmf().createEntityManager();
               Query query = em.createNamedQuery("TipoCaja.findByIdTipoCaja",TipoCaja.class);
                query.setParameter("idTipoCaja", Integer.parseInt(value));
                TipoCaja tipoCaja = (TipoCaja) query.getSingleResult();
                return tipoCaja;
            } catch(NumberFormatException e) {
                throw new ConverterException(new FacesMessage(FacesMessage.SEVERITY_ERROR, "Error", "No es un tipo de gasto válido"));
            }
        }
        else {
            return null;
        }
    }

    @Override
    public String getAsString(FacesContext context, UIComponent component, Object object) {
        if(object != null) {
            if(object.getClass() == String.class){
                return (String) object;
            }else{
                return String.valueOf(((TipoCaja) object).getIdTipoCaja());
            }
        }
        else {
            return null;
        }
    }
}