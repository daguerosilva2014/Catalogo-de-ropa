package com.catalogoropa.seguridad;

import java.time.Duration;

public class DemasiadosIntentosException extends RuntimeException {

    private final Duration espera;

    public DemasiadosIntentosException(Duration espera) {
        super("Se superó el límite de intentos");
        this.espera = espera;
    }

    public Duration getEspera() {
        return espera;
    }
}
