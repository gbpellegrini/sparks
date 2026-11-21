package com.aerialt.sparks;

import java.time.Clock;
import java.time.Instant;

import com.aerialt.sparks.common.config.ClockConfig;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

/**
 * Reemplaza el reloj del sistema por uno fijo: ningún test depende de la fecha real.
 */
@TestConfiguration(proxyBeanMethods = false)
public class ClockFijoConfig {

    /** 15/03/2026 09:00 en Buenos Aires. */
    public static final Instant AHORA = Instant.parse("2026-03-15T12:00:00Z");

    @Bean
    @Primary
    Clock clockFijo() {
        return Clock.fixed(AHORA, ClockConfig.ZONA_NEGOCIO);
    }
}
