package com.aerialt.sparks.ubicaciones.dto;

import com.aerialt.sparks.ubicaciones.TipoUbicacion;

/**
 * Una ubicación suelta, con la referencia a su padre.
 */
public record UbicacionResponse(Long id, String codigo, String nombre, TipoUbicacion tipo, Long padreId) {
}
