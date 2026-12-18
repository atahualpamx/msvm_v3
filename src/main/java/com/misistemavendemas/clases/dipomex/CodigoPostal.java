package com.misistemavendemas.clases.dipomex;

import com.misistemavendemas.dto.CiudadDTO;
import java.util.List;

/**
 *
 * @author UsuarioSG
 */
public class CodigoPostal {
    private String estado ;
    private String estado_abreviatura ;
    private String municipio ;
    private String centro_reparto ;
    private String codigo_postal ;
    private CiudadDTO ciudad;
    private List<String> colonias ;

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public String getEstado_abreviatura() {
        return estado_abreviatura;
    }

    public void setEstado_abreviatura(String estado_abreviatura) {
        this.estado_abreviatura = estado_abreviatura;
    }

    public String getMunicipio() {
        return municipio;
    }

    public void setMunicipio(String municipio) {
        this.municipio = municipio;
    }

    public String getCentro_reparto() {
        return centro_reparto;
    }

    public void setCentro_reparto(String centro_reparto) {
        this.centro_reparto = centro_reparto;
    }

    public String getCodigo_postal() {
        return codigo_postal;
    }

    public void setCodigo_postal(String codigo_postal) {
        this.codigo_postal = codigo_postal;
    }

    public CiudadDTO getCiudad() {
        return ciudad;
    }

    public void setCiudad(CiudadDTO ciudad) {
        this.ciudad = ciudad;
    }

    public List<String> getColonias() {
        return colonias;
    }

    public void setColonias(List<String> colonias) {
        this.colonias = colonias;
    }
    
    
}
