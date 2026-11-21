package com.aerialt.sparks.security.dto;

import java.time.Instant;

import com.aerialt.sparks.security.Rol;

/** Respuesta del login: el token para el header Authorization y datos básicos para el frontend. */
public record LoginResponse(
        String token,
        String tipo,
        Instant expira,
        Long usuarioId,
        String nombre,
        Rol rol
) {
}
