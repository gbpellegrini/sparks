package com.aerialt.sparks.equipos;

/** Tipos de evento del historial de un equipo. Coinciden con el CHECK de equipo_evento.tipo. */
public enum TipoEvento {
    ALTA,
    CAMBIO_ESTADO,
    TRASLADO,
    OT_CREADA,
    OT_CERRADA,
    INSPECCION_REGISTRADA,
    BAJA
}
