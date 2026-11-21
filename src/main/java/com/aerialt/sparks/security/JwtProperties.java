package com.aerialt.sparks.security;

import java.nio.charset.StandardCharsets;
import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuración de los JWT (prefijo sparks.jwt en application.yml).
 *
 * @param secret     clave HS256; debe tener al menos 32 bytes
 * @param expiracion validez del token, ej. 60m
 */
@ConfigurationProperties(prefix = "sparks.jwt")
public record JwtProperties(String secret, Duration expiracion) {

    public JwtProperties {
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("sparks.jwt.secret debe tener al menos 32 bytes para HS256");
        }
    }
}
