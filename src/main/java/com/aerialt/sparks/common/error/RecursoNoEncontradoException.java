package com.aerialt.sparks.common.error;

/**
 * El recurso pedido no existe. Se traduce a HTTP 404.
 */
public class RecursoNoEncontradoException extends DominioException {

    public RecursoNoEncontradoException(String recurso, Object id) {
        super("RECURSO_NO_ENCONTRADO", "No existe %s con id %s".formatted(recurso, id));
    }
}
