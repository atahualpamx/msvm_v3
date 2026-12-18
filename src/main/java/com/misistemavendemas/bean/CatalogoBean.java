package com.misistemavendemas.bean;

import com.misistemavendemas.entities.Empresa;
import com.misistemavendemas.util.EncryptDecryptUtil;
import jakarta.inject.Named;
import jakarta.faces.view.ViewScoped;
import java.io.Serializable;
import java.util.Map;
import java.util.logging.Logger;
import jakarta.annotation.PostConstruct;
import jakarta.faces.context.FacesContext;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

/**
 *
 * @author AtahualpaCreativo
 */
@Named(value = "catalogoBean")
@ViewScoped
public class CatalogoBean implements Serializable {
    private static final Logger LOG = Logger.getLogger(ProductoBean.class.getCanonicalName());
    @PersistenceContext(unitName = "amx-corePU")
    private EntityManager em;
    
    private Empresa empresa;

    public Empresa getEmpresa() {
        return empresa;
    }

    public void setEmpresa(Empresa empresa) {
        this.empresa = empresa;
    }
    
    
    public CatalogoBean() {
    }
    
    @PostConstruct
    public void init(){
        Integer idEmpresa = null;
        boolean esExclusivo = false;
        FacesContext fc = FacesContext.getCurrentInstance();
        Map<String, String> params = fc.getExternalContext().getRequestParameterMap();
        String tokenCifrado = params.get("c");
        if (tokenCifrado != null) {
            String descifrado = EncryptDecryptUtil.desencriptar(tokenCifrado.replace(" ", "+"));
            String[] partes = descifrado == null ? new String[0] : descifrado.split("\\|");
            if (partes.length >= 2) {
                try {
                    idEmpresa = Integer.parseInt(partes[0]);
                    esExclusivo = "1".equals(partes[1]);
                } catch (NumberFormatException e) {
                    idEmpresa = null;
                }
            }
        }
        
        this.empresa = idEmpresa == null ? null : em.find(Empresa.class, idEmpresa);
    }            
}
