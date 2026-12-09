package com.catalogoropa.seguridad;

import java.util.List;

public class AltaAdministradorRechazadaException extends RuntimeException {

    private final List<String> motivos;

    public AltaAdministradorRechazadaException(List<String> motivos) {
        super(String.join(" ", motivos));
        this.motivos = List.copyOf(motivos);
    }

    public List<String> getMotivos() {
        return motivos;
    }
}
