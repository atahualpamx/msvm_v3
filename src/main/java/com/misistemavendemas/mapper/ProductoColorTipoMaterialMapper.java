package com.misistemavendemas.mapper;


import com.misistemavendemas.dto.ProductoColorTipoMaterialDTO;
import com.misistemavendemas.entities.ProductoColorTipoMaterial;
import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;

/**
 *
 * @author AtahualpaCreativo
 */
@Mapper
public interface ProductoColorTipoMaterialMapper {
    ProductoColorTipoMaterialMapper INSTANCE = Mappers.getMapper(ProductoColorTipoMaterialMapper.class);
    
    ProductoColorTipoMaterialDTO toDTO(ProductoColorTipoMaterial color);
    List<ProductoColorTipoMaterialDTO> toDTO(List<ProductoColorTipoMaterial> colors);
    
    ProductoColorTipoMaterial toEntity(ProductoColorTipoMaterialDTO dto);
    List<ProductoColorTipoMaterial> toEntity(List<ProductoColorTipoMaterialDTO> dtos);
}
