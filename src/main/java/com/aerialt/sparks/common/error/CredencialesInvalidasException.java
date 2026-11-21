package com.aerialt.sparks.common.error;

/**
 * Login fallido. El mismo mensaje para "no existe el email" y "contraseña incorrecta",
 * así nadie puede averiguar qué emails están registrados. Se traduce a HTTP 401.
 */
public class CredencialesInvalidasException extends DominioException {

    public CredencialesInvalidasException() {
        super("CREDENCIALES_INVALIDAS", "Email o contraseña incorrectos");
    }
}
