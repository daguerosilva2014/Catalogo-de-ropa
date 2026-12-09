package com.catalogoropa.comun;

/** Lo pedido no existe. Se responde 404 con el mensaje de la excepción. */
public class RecursoNoEncontradoException extends RuntimeException {

    public RecursoNoEncontradoException(String mensaje) {
        super(mensaje);
    }
}
