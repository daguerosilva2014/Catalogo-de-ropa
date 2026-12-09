package com.catalogoropa.seguridad;

/** El enlace no existe, venció o ya se usó. Los tres casos se informan igual. */
public class EnlaceRecuperacionInvalidoException extends RuntimeException {

    public EnlaceRecuperacionInvalidoException() {
        super("Enlace de recuperación inválido");
    }
}
