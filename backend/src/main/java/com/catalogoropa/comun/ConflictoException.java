package com.catalogoropa.comun;

/**
 * La operación choca con el estado actual de los datos (por ejemplo, un nombre repetido). Se responde 409
 * con el mensaje de la excepción, que debe poder mostrarse al usuario.
 */
public class ConflictoException extends RuntimeException {

    public ConflictoException(String mensaje) {
        super(mensaje);
    }
}
