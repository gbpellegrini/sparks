package com.aerialt.sparks.equipos.dto;

import java.time.Instant;

import com.aerialt.sparks.equipos.TipoEvento;

/** Una línea del historial de un equipo. */
public record EquipoEventoResponse(
        Long id,
        TipoEvento tipo,
        String descripcion,
        Long usuarioId,
        String refTipo,
        Long refId,
        Instant fecha
) {
}
