package com.aerialt.sparks.equipos;

import com.aerialt.sparks.equipos.dto.EquipoEventoResponse;
import com.aerialt.sparks.equipos.dto.EquipoResponse;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

/** Entidad → DTO. Los equipos se crean solo con Equipo.crear(), nunca desde el mapper. */
@Mapper
public interface EquipoMapper {

    @Mapping(target = "ubicacionId", source = "ubicacion.id")
    @Mapping(target = "ubicacionCodigo", source = "ubicacion.codigo")
    EquipoResponse aResponse(Equipo equipo);

    EquipoEventoResponse aResponse(EquipoEvento evento);
}
