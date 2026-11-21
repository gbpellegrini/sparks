package com.aerialt.sparks.equipos;

import java.time.LocalDate;

public record DatosEquipo(
    String nombre,
    TipoEquipo tipo,
    String fabricante,        
    String modelo,
    String nroSerie,
    Criticidad criticidad,
    LocalDate fechaInstalacion
) {}
