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
import com.misistemavendemas.entities.CartaPorte;
import com.misistemavendemas.util.EntityUtil;

/**
 *
 * @author ATahualpa
 */
@FacesConverter(value = "cartaPorteConverter")
public class CartaPorteConverter extends EntityUtil implements Converter {
    
    @Override
    public Object getAsObject(FacesContext context, UIComponent component, String value) {
        if(value != null && value.trim().length() > 0) {
            try {
               EntityManager em = getEmf().createEntityManager();
               Query query = em.createNamedQuery("CartaPorte.findByIdCartaPorte", CartaPorte.class);
                query.setParameter("idCartaPorte", Integer.parseInt(value));
                CartaPorte cartaPorte = (CartaPorte) query.getSingleResult();
                return cartaPorte;
            } catch(NumberFormatException e) {
                throw new ConverterException(new FacesMessage(FacesMessage.SEVERITY_ERROR, "Error", "No es una línea válida"));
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
                return String.valueOf(((CartaPorte) object).getIdCartaPorte());
            }
        }
        else {
            return null;
        }
    }
}