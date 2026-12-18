/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package com.misistemavendemas.bean;

import java.io.Serializable;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.annotation.PostConstruct;
import javax.faces.context.FacesContext;
import javax.inject.Named;
import javax.inject.Inject;
import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;
import com.misistemavendemas.entities.Tienda;
import javax.enterprise.context.SessionScoped;

/**
 *
 * @author AtahualpaMx
 */
@Named(value = "pushBean")
@SessionScoped
public class PushBean implements Serializable{
    @PersistenceContext(unitName = "amx-corePU") private EntityManager em;
    @Inject private PushService pushService;
    
    private static final Logger LOG = Logger.getLogger(PushBean.class.getCanonicalName());
    private Tienda tienda;
    private int idTienda;

    public int getIdTienda() {
        return idTienda;
    }

    public void setIdTienda(int idTienda) {
        this.idTienda = idTienda;
    }
    
    public Tienda getTienda() {
        return tienda;
    }

    public void setTienda(Tienda tienda) {
        this.tienda = tienda;
        if (tienda != null) {
            this.idTienda = tienda.getIdTienda();
        }
    }
    
    @PostConstruct
    public void init(){
//        try {
//            /* Se carga usuario desde la sesión */
//            FacesContext fc = FacesContext.getCurrentInstance();
//            ExternalContext ec = fc.getExternalContext();
//            ec.getSession(true);
//            ec.getFlash().setKeepMessages(true);
//            HttpSession session = (HttpSession) ec.getSession(false);
//            Usuario usuario = (Usuario) session.getAttribute("amxUsr");
//            if (usuario != null) {
//                Query query = this.em.createQuery("SELECT t.idTienda FROM EmpleadoTienda t "
//                        + "WHERE t.idEmpleado = :idEmpleado AND t.baja = false", Tienda.class);
//                query.setParameter("idEmpleado", usuario.getIdEmpleado());
//                this.tienda = (Tienda) query.setMaxResults(1).getSingleResult();
//            }
//        } catch (Exception ee) {
//            LOG.log(Level.SEVERE, ee.getMessage());
//        }
    }
    
    /** Envío por el servicio de aplicación (valida que la tienda sea de la empresa del usuario). */
    public boolean enviarATienda(String message, int idTienda) {
        return pushService.enviarDeUsuario(usuarioSesion(), idTienda, message);
    }

    private com.misistemavendemas.entities.Usuario usuarioSesion() {
        FacesContext fc = FacesContext.getCurrentInstance();
        if (fc == null) {
            return null;
        }
        javax.servlet.http.HttpSession ses = (javax.servlet.http.HttpSession) fc.getExternalContext().getSession(false);
        return ses == null ? null : (com.misistemavendemas.entities.Usuario) ses.getAttribute("amxUsr");
    }

    public PushBean() {
    }

    public void mandaMensaje(){
        try{
            FacesContext context = FacesContext.getCurrentInstance();
            Map<String,String> params = context.getExternalContext().getRequestParameterMap();
            String mensaje = params.get("myMessage");
            int idStore = Integer.valueOf(params.get("idTienda"));
            if (!enviarATienda(mensaje, idStore)) {
                LOG.log(Level.WARNING, "Aviso no enviado (tienda fuera de la empresa o mensaje inválido)");
            }
        }catch(Exception ee){
            LOG.log(Level.SEVERE, ee.getMessage(), ee);
        }
    }
    
    public void mandaMensajeDemo(){
        try{
            //mandaMensaje();
           // sendMessage("Este es un mensaje de demostración. Así se ve. ¡WOW!", this.tienda.getIdTienda());
            enviarATienda("Este es un mensaje de demostración. Así se ve. ¡WOW!", this.idTienda);
        }catch(Exception ee){
            LOG.log(Level.SEVERE, ee.getMessage(), ee);
        }
    }
}