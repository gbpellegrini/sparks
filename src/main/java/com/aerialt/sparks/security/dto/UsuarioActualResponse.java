package com.aerialt.sparks.security.dto;

import com.aerialt.sparks.security.Rol;

/** El usuario dueño del token, leído de sus claims (sin consultar la base). */
public record UsuarioActualResponse(Long id, String email, String nombre, Rol rol) {
}
