package com.aerialt.sparks.equipos.dto;

import java.time.LocalDate;

import com.aerialt.sparks.equipos.Criticidad;
import com.aerialt.sparks.equipos.DatosEquipo;
import com.aerialt.sparks.equipos.TipoEquipo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Alta de un equipo. */
public record CrearEquipoRequest(
        @NotBlank
        @Pattern(regexp = "^[A-Z]{1,4}-\\d{3}[A-Z]?$", message = "formato de tag inválido, ej. P-101A")
        String tag,

        @NotBlank @Size(max = 120) String nombre,
        @NotNull TipoEquipo tipo,
        @Size(max = 80) String fabricante,
        @Size(max = 80) String modelo,
        @Size(max = 80) String nroSerie,
        @NotNull Criticidad criticidad,
        @PastOrPresent LocalDate fechaInstalacion,
        @NotNull Long ubicacionId
) {
    /** Convierte el request en los datos de dominio que entiende Equipo. */
    public DatosEquipo datos() {
        return new DatosEquipo(nombre, tipo, fabricante, modelo, nroSerie, criticidad, fechaInstalacion);
    }
}
