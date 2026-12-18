/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package com.misistemavendemas.util;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 *
 * @author ATahualpa
 */
public class PropertiesLabel {
    private final static String PROP_FILE = "label_es.properties";
    
    public String getValueFromKey(String key) throws IOException {
        InputStream inputStream = this.getClass().getClassLoader().getResourceAsStream(PROP_FILE);
        Properties properties = new Properties();
        properties.load(inputStream);
        String propValue = properties.getProperty(key);
        return propValue;
    }
}
