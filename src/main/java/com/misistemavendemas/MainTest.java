package com.misistemavendemas;

import com.misistemavendemas.util.MyUtil;

/**
 *
 * @author AtahualpaCreativo
 */
public class MainTest {
    public static void main(String[] args){
        //String token = MyUtil.generateApiToken(20);
        String token = MyUtil.generateApiToken("Yo Soy Mexi-co", "autorizado");
        System.out.println("Token generado: "+token);
    }
}
