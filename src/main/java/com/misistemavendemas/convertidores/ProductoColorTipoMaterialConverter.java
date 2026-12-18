/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package com.misistemavendemas.convertidores;

import javax.faces.application.FacesMessage;
import javax.faces.component.UIComponent;
import javax.faces.context.FacesContext;
import javax.faces.convert.Converter;
import javax.faces.convert.ConverterException;
import javax.faces.convert.FacesConverter;
import javax.persistence.EntityManager;
import javax.persistence.Query;
import com.misistemavendemas.entities.ProductoColorTipoMaterial;
import com.misistemavendemas.util.EntityUtil;

/**
 *
 * @author ATahualpa
 */
@FacesConverter(value = "productoColorTipoMaterialConverter")
public class ProductoColorTipoMaterialConverter extends EntityUtil implements Converter {
    
    @Override
    public Object getAsObject(FacesContext context, UIComponent component, String value) {
        if(value != null && value.trim().length() > 0) {
            try {
               EntityManager em = getEmf().createEntityManager();
               Query query = em.createNamedQuery("ProductoColorTipoMaterial.findByIdProductoColorTipoMaterial", ProductoColorTipoMaterial.class);
                query.setParameter("idProductoColorTipoMaterial", Integer.parseInt(value));
                ProductoColorTipoMaterial productoColorTipoMaterial = (ProductoColorTipoMaterial) query.getSingleResult();
                return productoColorTipoMaterial;
            } catch(NumberFormatException e) {
                throw new ConverterException(new FacesMessage(FacesMessage.SEVERITY_ERROR, "Error", "No es un productoColorTipoMaterial válido"));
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
                return String.valueOf(((ProductoColorTipoMaterial) object).getIdProductoColorTipoMaterial());
            }
        }
        else {
            return null;
        }
    }
}