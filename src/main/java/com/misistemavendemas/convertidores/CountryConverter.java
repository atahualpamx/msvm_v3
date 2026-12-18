package com.misistemavendemas.convertidores;

/**
 *
 * @author AtahualpaCreativo
 */
import com.misistemavendemas.clases.countries.Countries;
import javax.faces.application.FacesMessage;
import javax.faces.component.UIComponent;
import javax.faces.context.FacesContext;
import javax.faces.convert.Converter;
import javax.faces.convert.ConverterException;
import javax.faces.convert.FacesConverter;

@FacesConverter("countryConverter")
public class CountryConverter implements Converter<Countries> {

    @Override
    public Countries getAsObject(FacesContext context, UIComponent component, String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }

        try {
            
        } catch (Exception e) {
            // Maneja la excepción si el objeto no se puede convertir
            throw new ConverterException(new FacesMessage(FacesMessage.SEVERITY_ERROR, "Error de Conversión", "No se pudo convertir el país."));
        }
        return null;
    }

    @Override
    public String getAsString(FacesContext context, UIComponent component, Countries value) {
        if (value == null) {
            return "";
        }
        // Devuelve una cadena que identifique de forma única al objeto,
        // en este caso, el nombre común del país.
        return value.getName().getCommon();
    }
}
