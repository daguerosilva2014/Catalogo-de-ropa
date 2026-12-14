package com.catalogoropa.ventas;

import java.util.List;

/** Alguna variante no se puede vender (falta stock o precio). Se responde 409 con un problema por variante. */
class VentaRechazadaException extends RuntimeException {

    private final List<String> problemas;

    VentaRechazadaException(List<String> problemas) {
        super("No se registró la venta: revisá las prendas indicadas.");
        this.problemas = List.copyOf(problemas);
    }

    List<String> getProblemas() {
        return problemas;
    }
}
