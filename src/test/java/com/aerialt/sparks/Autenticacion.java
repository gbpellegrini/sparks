package com.aerialt.sparks;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

import com.aerialt.sparks.security.Rol;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/**
 * Autentica un request de MockMvc con un JWT de prueba, sin pasar por el login.
 * Para probar el login y la validación real del token está AuthIT.
 */
public final class Autenticacion {

    private Autenticacion() {
    }

    public static RequestPostProcessor supervisor() {
        return comoRol(Rol.SUPERVISOR);
    }

    public static RequestPostProcessor comoRol(Rol rol) {
        return jwt()
                .jwt(token -> token.subject("1").claim("rol", rol.name()))
                .authorities(new SimpleGrantedAuthority("ROLE_" + rol.name()));
    }
}
