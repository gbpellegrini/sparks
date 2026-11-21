package com.aerialt.sparks.common.error;

/**
 * Violación de una regla de negocio (R1 a R6). El código identifica la regla,
 * ej. {@code R1_PERMISO_REQUERIDO}. Se traduce a HTTP 409.
 */
public class ReglaNegocioException extends DominioException {

    public ReglaNegocioException(String codigo, String mensaje) {
        super(codigo, mensaje);
    }
}
