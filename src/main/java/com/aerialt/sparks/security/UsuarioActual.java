package com.aerialt.sparks.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

/** Da acceso al usuario autenticado del request actual. */
@Component
public class UsuarioActual {

    /** Id del usuario logueado, o null si no hay request de un usuario (ej. un job del sistema). */
    public Long id() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth instanceof JwtAuthenticationToken token) {
            return Long.valueOf(token.getToken().getSubject());
        }
        return null;
    }
}
