package com.aerialt.sparks.equipos.dto;

import java.time.LocalDate;

import com.aerialt.sparks.equipos.Criticidad;
import com.aerialt.sparks.equipos.DatosEquipo;
import com.aerialt.sparks.equipos.TipoEquipo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

/**
 * Modificación de un equipo. No incluye el tag porque no se puede cambiar.
 * Si ubicacionId es distinta de la actual, el service registra un traslado.
 */
public record ModificarEquipoRequest(
        @NotBlank @Size(max = 120) String nombre,
        @NotNull TipoEquipo tipo,
        @Size(max = 80) String fabricante,
        @Size(max = 80) String modelo,
        @Size(max = 80) String nroSerie,
        @NotNull Criticidad criticidad,
        @PastOrPresent LocalDate fechaInstalacion,
        @NotNull Long ubicacionId
) {
    public DatosEquipo datos() {
        return new DatosEquipo(nombre, tipo, fabricante, modelo, nroSerie, criticidad, fechaInstalacion);
    }
}
