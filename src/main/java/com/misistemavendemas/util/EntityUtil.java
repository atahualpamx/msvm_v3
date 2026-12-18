/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package com.misistemavendemas.util;

import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;

/**
 *
 * @author atahualpamx
 */
public class EntityUtil {
    /** Una sola fábrica por aplicación: crearla por instancia agota conexiones y memoria. */
    private static volatile EntityManagerFactory emf;

    public EntityManagerFactory getEmf() {
        if (emf == null) {
            synchronized (EntityUtil.class) {
                if (emf == null) {
                    emf = Persistence.createEntityManagerFactory("amx-corePU");
                }
            }
        }
        return emf;
    }

    public void setEmf(EntityManagerFactory nuevo) {
        synchronized (EntityUtil.class) {
            emf = nuevo;
        }
    }
}
