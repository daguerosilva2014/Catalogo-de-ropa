package com.catalogoropa.seguridad;

import java.util.List;

/** La contraseña nueva no cumple la política; contiene los requisitos que faltan. */
public class ContrasenaInvalidaException extends RuntimeException {

    private final List<String> incumplimientos;

    public ContrasenaInvalidaException(List<String> incumplimientos) {
        super("La contraseña no cumple la política");
        this.incumplimientos = List.copyOf(incumplimientos);
    }

    public List<String> getIncumplimientos() {
        return incumplimientos;
    }
}
