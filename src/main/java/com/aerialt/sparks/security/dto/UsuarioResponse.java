package com.aerialt.sparks.security.dto;

import java.time.Instant;

import com.aerialt.sparks.security.Rol;

/** Un usuario tal como lo ve el admin. Nunca incluye la contraseña ni su hash. */
public record UsuarioResponse(Long id, String email, String nombre, Rol rol, boolean activo, Instant createdAt) {
}
