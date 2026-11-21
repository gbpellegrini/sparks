package com.aerialt.sparks.ubicaciones;

/**
 * Nivel de una ubicación en la jerarquía PLANTA → AREA → UNIDAD.
 */
public enum TipoUbicacion {
    PLANTA,
    AREA,
    UNIDAD;

    /** Tipo que debe tener el padre; {@code null} si este nivel no lleva padre. */
    public TipoUbicacion tipoPadreRequerido() {
        return switch (this) {
            case PLANTA -> null;
            case AREA -> PLANTA;
            case UNIDAD -> AREA;
        };
    }
}
