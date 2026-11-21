package com.aerialt.sparks.common.error;

/**
 * Se intentó una transición de estado que no corresponde al estado actual
 * (ej. iniciar una OT que no está ASIGNADA). Se traduce a HTTP 409.
 */
public class TransicionInvalidaException extends DominioException {

    public TransicionInvalidaException(String mensaje) {
        super("TRANSICION_INVALIDA", mensaje);
    }

    public TransicionInvalidaException(String codigo, String mensaje) {
        super(codigo, mensaje);
    }
}
