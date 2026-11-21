package com.aerialt.sparks.equipos.dto;

import com.aerialt.sparks.equipos.EstadoEquipo;

import jakarta.validation.constraints.NotNull;

/** Cambio manual de estado de un equipo (OPERATIVO ↔ FUERA_DE_SERVICIO). */
public record CambioEstadoRequest(@NotNull EstadoEquipo estado) {
}
