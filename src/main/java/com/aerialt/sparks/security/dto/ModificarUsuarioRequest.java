package com.aerialt.sparks.security.dto;

import com.aerialt.sparks.security.Rol;

/** PATCH de un usuario: cada campo es opcional; null significa "no cambiar". */
public record ModificarUsuarioRequest(Rol rol, Boolean activo) {
}
