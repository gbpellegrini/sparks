package com.aerialt.sparks.equipos.dto;

import com.aerialt.sparks.equipos.Criticidad;
import com.aerialt.sparks.equipos.EstadoEquipo;
import com.aerialt.sparks.equipos.TipoEquipo;

/** Filtros opcionales del listado. Un campo null significa "no filtrar por esto". */
public record EquipoFiltro(
        TipoEquipo tipo,
        EstadoEquipo estado,
        Criticidad criticidad,
        Long ubicacionId,
        String q
) {
}
