package com.aerialt.sparks.ubicaciones.dto;

import java.util.List;

import com.aerialt.sparks.ubicaciones.TipoUbicacion;

/**
 * Un nodo del árbol de ubicaciones, con sus hijos anidados.
 */
public record UbicacionArbolResponse(
        Long id,
        String codigo,
        String nombre,
        TipoUbicacion tipo,
        List<UbicacionArbolResponse> hijos) {
}
