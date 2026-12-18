/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.misistemavendemas.convertidores;

import com.misistemavendemas.entities.AlmacenProducto;
import com.misistemavendemas.util.EntityUtil;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.component.UIComponent;
import jakarta.faces.context.FacesContext;
import jakarta.faces.convert.Converter;
import jakarta.faces.convert.ConverterException;
import jakarta.faces.convert.FacesConverter;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;

/**
 *
 * @author UsuarioSG
 */
@FacesConverter(value = "almacenProductoConverter")
public class AlmacenProductoConverter extends EntityUtil implements Converter {
    
    @Override
    public Object getAsObject(FacesContext context, UIComponent component, String value) {
        if(value != null && value.trim().length() > 0) {
            try {
               EntityManager em = getEmf().createEntityManager();
               Query query = em.createNamedQuery("AlmacenProducto.findByIdAlmacenProducto", AlmacenProducto.class);
                query.setParameter("idAlmacenProducto", Integer.parseInt(value));
                AlmacenProducto almacen = (AlmacenProducto) query.getSingleResult();
                return almacen;
            } catch(NumberFormatException e) {
                throw new ConverterException(new FacesMessage(FacesMessage.SEVERITY_ERROR, "Error", "No es un almacén válida"));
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
                return String.valueOf(((AlmacenProducto) object).getIdAlmacen());
            }
        }
        else {
            return null;
        }
    }
}
