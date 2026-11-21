package com.aerialt.sparks;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.data.web.config.EnableSpringDataWebSupport;
import org.springframework.data.web.config.EnableSpringDataWebSupport.PageSerializationMode;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Punto de entrada de Sparks, la API de mantenimiento y seguridad de planta.
 * El scheduling queda habilitado para los jobs de preventivos y vencimientos (etapas 4 a 6).
 */
@SpringBootApplication
@ConfigurationPropertiesScan
@EnableScheduling
@EnableSpringDataWebSupport(pageSerializationMode = PageSerializationMode.VIA_DTO)
public class SparksApplication {

    public static void main(String[] args) {
        SpringApplication.run(SparksApplication.class, args);
    }
}
