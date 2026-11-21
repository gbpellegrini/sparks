package com.aerialt.sparks.equipos.dto;

import java.time.LocalDate;

import com.aerialt.sparks.equipos.Criticidad;
import com.aerialt.sparks.equipos.EstadoEquipo;
import com.aerialt.sparks.equipos.TipoEquipo;

/** Lo que la API devuelve de un equipo. */
public record EquipoResponse(
        Long id,
        String tag,
        String nombre,
        TipoEquipo tipo,
        String fabricante,
        String modelo,
        String nroSerie,
        Criticidad criticidad,
        EstadoEquipo estado,
        Long ubicacionId,
        String ubicacionCodigo,
        LocalDate fechaInstalacion,
        Long version
) {
}
