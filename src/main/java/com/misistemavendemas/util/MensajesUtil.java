/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package com.misistemavendemas.util;

import java.text.MessageFormat;
import java.util.Locale;
import java.util.MissingResourceException;
import java.util.ResourceBundle;

import jakarta.faces.context.FacesContext;

/**
 *
 * @author ATahualpa
 */
public class MensajesUtil {

    public static String getMessageResource(String key, Object[] arguments, String messagesBaseName) {

        Locale locale = new Locale("es", "ES", ""); //ControllerUtil.getController().getUsuario().getLocale();

        FacesContext context = FacesContext.getCurrentInstance();

        if (locale == null || context == null) {
            locale = Locale.getDefault();
        } else {
            if (context.getViewRoot() != null) {
                locale = context.getViewRoot().getLocale();
            }
        }

        String resourceString;

        try {
            ResourceBundle bundle = ResourceBundle.getBundle(messagesBaseName,
                    locale);
            resourceString = bundle.getString(key);
        } catch (MissingResourceException e) {
            return key;
        }

        if (arguments == null) {
            return resourceString;
        }

        MessageFormat format = new MessageFormat(resourceString,
                locale);

        return format.format(arguments);
    }
}
