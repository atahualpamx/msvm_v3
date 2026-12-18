/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package com.misistemavendemas.util;

import com.misistemavendemas.entities.Usuario;
import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 *
 * @author AtahualpaMx
 */
public class EntitiesConvert {
    
    public static void convierteUsuario(Usuario usuario) {
        Map<String, Object> myObjectAsDict = new HashMap<>();
        Field[] allFields = usuario.getClass().getDeclaredFields();
        for (Field field : allFields) {
            try {
                Class<?> targetType = field.getType();                
                Object objectValue = targetType.newInstance();
                Object value = field.get(objectValue);
                myObjectAsDict.put(field.getName(), value);
            } catch (InstantiationException ex) {
                Logger.getLogger(EntitiesConvert.class.getName()).log(Level.SEVERE, null, ex);
            } catch (IllegalAccessException ex) {
                Logger.getLogger(EntitiesConvert.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }
    
}
