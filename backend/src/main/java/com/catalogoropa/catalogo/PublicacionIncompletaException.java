package com.catalogoropa.catalogo;

import java.util.List;

/** Se intentó publicar una prenda a la que le faltan datos. Se responde 422 con la lista de lo que falta. */
class PublicacionIncompletaException extends RuntimeException {

    private final List<String> faltantes;

    PublicacionIncompletaException(List<String> faltantes) {
        super("Para publicar la prenda falta completar algunos datos.");
        this.faltantes = List.copyOf(faltantes);
    }

    List<String> getFaltantes() {
        return faltantes;
    }
}
