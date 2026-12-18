/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package com.misistemavendemas.bean;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import jakarta.annotation.PostConstruct;
import jakarta.inject.Named;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import com.misistemavendemas.entities.Empresa;
import java.util.ResourceBundle;
import jakarta.faces.context.ExternalContext;
import jakarta.faces.context.FacesContext;
import jakarta.servlet.http.HttpSession;
import com.misistemavendemas.entities.UnidadMedida;
import com.misistemavendemas.entities.Usuario;
import java.util.LinkedHashMap;
import java.util.Map;
import jakarta.annotation.Resource;
import jakarta.faces.model.SelectItem;
import jakarta.faces.model.SelectItemGroup;
import jakarta.faces.view.ViewScoped;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.UserTransaction;

/**
 *
 * @author ATahualpa
 */
@ViewScoped
@Named("unidadMedidaBean")
public class UnidadMedidaBean implements Serializable {
    private static final Logger LOG = Logger.getLogger(UnidadMedidaBean.class.getCanonicalName());
    @PersistenceContext(unitName = "amx-corePU")
    private EntityManager em;
    @Resource
    private UserTransaction uTx;
    ResourceBundle bundle;
    private Query query = null;
    private Empresa empresa;
    private UnidadMedida tipoGasto;
    private List<UnidadMedida> lstUnidadMedida;
    
    public Empresa getEmpresa() {
        return empresa;
    }

    public void setEmpresa(Empresa empresa) {
        this.empresa = empresa;
    }

    public UnidadMedida getUnidadMedida() {
        return tipoGasto;
    }

    public void setUnidadMedida(UnidadMedida tipoGasto) {
        this.tipoGasto = tipoGasto;
    }

    public List<UnidadMedida> getLstUnidadMedida() {
        return lstUnidadMedida;
    }

    public void setLstUnidadMedida(List<UnidadMedida> lstUnidadMedida) {
        this.lstUnidadMedida = lstUnidadMedida;
    }
    
    public UnidadMedidaBean() {
        tipoGasto = new UnidadMedida();
    }

    @PostConstruct
    void init() {
        try {
            /* Se carga usuario desde la sesión */
            FacesContext fc = FacesContext.getCurrentInstance();
            ExternalContext ec = fc.getExternalContext();
            ec.getSession(true);
            ec.getFlash().setKeepMessages(true);
            this.bundle = ResourceBundle.getBundle("mensaje", fc.getViewRoot().getLocale());
                HttpSession session = (HttpSession) ec.getSession(false);
                Usuario usuario = (Usuario) session.getAttribute("amxUsr");
                if(usuario != null){
                    this.empresa = usuario.getIdEmpresa();
                }
            cargarUnidadMedidas();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }
    
    public void cargarUnidadMedidas(){
        try {
            this.query = this.em.createQuery("SELECT p FROM UnidadMedida p ORDER BY p.tipo, p.nombre", UnidadMedida.class);
            this.lstUnidadMedida = new ArrayList<>();
            this.lstUnidadMedida = this.query.getResultList();
        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage());
        }
    }
    
    public List<SelectItem> cargarUnidadesAgrupadas() {
        List<SelectItem> lstUnidadesAgrupadas  = new ArrayList<>();
        try {
            // Consulta ordenada por tipo y nombre
            List<UnidadMedida> lista = this.em.createQuery(
                    "SELECT p FROM UnidadMedida p ORDER BY p.tipo, p.nombre",
                    UnidadMedida.class
            ).getResultList();

            // Agrupamos las unidades en un Map manteniendo el orden de inserción
            Map<String, List<SelectItem>> mapaGrupos = new LinkedHashMap<>();

            for (UnidadMedida um : lista) {
                String grupo = um.getTipo() != null ? um.getTipo() : "OTRAS";

                mapaGrupos.putIfAbsent(grupo, new ArrayList<>());

                // Valor a mostrar en el combo (ej: "Pares (par)") y el objeto seleccionado
                String label = um.getNombre().toUpperCase() + (um.getAbr() != null ? " (" + um.getAbr() + ")" : "");
                mapaGrupos.get(grupo).add(new SelectItem(um, label));
            }

            // Convertimos el Map en la estructura SelectItemGroup requerida por JSF/PrimeFaces
            for (Map.Entry<String, List<SelectItem>> entry : mapaGrupos.entrySet()) {
                SelectItemGroup group = new SelectItemGroup(entry.getKey());
                group.setSelectItems(entry.getValue().toArray(new SelectItem[0]));
                lstUnidadesAgrupadas.add(group);
            }

        } catch (Exception ee) {
            LOG.log(Level.SEVERE, ee.getMessage(), ee);
        }
        
        return lstUnidadesAgrupadas;
    }
}