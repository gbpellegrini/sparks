package com.aerialt.sparks.common.config;

import java.time.Clock;
import java.time.ZoneId;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Hora del sistema como bean. Todo el código obtiene la fecha y hora de acá
 * (nunca con {@code now()} directo), así los tests pueden fijarla con un {@code Clock.fixed}.
 */
@Configuration
public class ClockConfig {

    /** Zona de negocio: los vencimientos en {@code LocalDate} se calculan en hora argentina. */
    public static final ZoneId ZONA_NEGOCIO = ZoneId.of("America/Argentina/Buenos_Aires");

    @Bean
    public Clock clock(@Value("${sparks.zona-horaria:America/Argentina/Buenos_Aires}") String zona) {
        return Clock.system(ZoneId.of(zona));
    }
}
