package com.aerialt.sparks.ubicaciones;

import java.util.List;

import com.aerialt.sparks.ubicaciones.dto.UbicacionArbolResponse;
import com.aerialt.sparks.ubicaciones.dto.UbicacionResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

/**
 * Entidad → DTO. La entidad se construye siempre con {@link Ubicacion#crear},
 * nunca desde el mapper, para que no se saltee la validación de jerarquía.
 */
@Mapper
public interface UbicacionMapper {

    @Mapping(target = "padreId", source = "padre.id")
    UbicacionResponse aResponse(Ubicacion ubicacion);

    UbicacionArbolResponse aNodo(Ubicacion ubicacion, List<UbicacionArbolResponse> hijos);
}
