package com.aerialt.sparks.security.dto;

import com.aerialt.sparks.security.Rol;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Alta de un usuario por el admin. La contraseña llega en texto plano y se guarda solo su hash. */
public record CrearUsuarioRequest(
        @NotBlank @Email @Size(max = 120) String email,
        @NotBlank @Size(min = 8, max = 72) String password,
        @NotBlank @Size(max = 120) String nombre,
        @NotNull Rol rol
) {
}
