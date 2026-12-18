package com.misistemavendemas.mapper;

import com.misistemavendemas.dto.CiudadDTO;
import com.misistemavendemas.entities.Ciudad;
import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

/**
 *
 * @author UsuarioSG
 */
@Mapper
public interface CiudadMapper {    
    CiudadMapper INSTANCE = Mappers.getMapper(CiudadMapper.class);
    CiudadDTO toDTO(Ciudad ciudad);
    List<CiudadDTO> toDTO(List<Ciudad> ciudades);
    Ciudad toEntity(CiudadDTO dto);
    List<Ciudad> toEntity(List<CiudadDTO> dtos);
}