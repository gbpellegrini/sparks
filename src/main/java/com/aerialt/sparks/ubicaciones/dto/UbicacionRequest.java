package com.aerialt.sparks.ubicaciones.dto;

import com.aerialt.sparks.ubicaciones.TipoUbicacion;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Alta y modificación de una ubicación. {@code padreId} es null solo para una PLANTA.
 */
public record UbicacionRequest(
        @NotBlank
        @Size(max = 30)
        @Pattern(regexp = "^[A-Z0-9-]+$", message = "solo mayúsculas, números y guiones")
        String codigo,

        @NotBlank
        @Size(max = 120)
        String nombre,

        @NotNull
        TipoUbicacion tipo,

        Long padreId) {
}
