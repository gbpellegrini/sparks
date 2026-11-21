package com.aerialt.sparks.common.error;

/**
 * Base de los errores de dominio. Cada error lleva un código estable
 * (ej. {@code R1_PERMISO_REQUERIDO}) que viaja al cliente en el ProblemDetail.
 */
public abstract class DominioException extends RuntimeException {

    private final String codigo;

    protected DominioException(String codigo, String mensaje) {
        super(mensaje);
        this.codigo = codigo;
    }

    public String getCodigo() {
        return codigo;
    }
}
