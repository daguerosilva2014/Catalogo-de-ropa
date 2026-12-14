package com.catalogoropa.ventas;

import java.util.List;

/**
 * Una venta o devolución no se puede registrar (por ejemplo, falta stock o se devuelve más de lo vendido).
 * Se responde 409 con un problema por prenda, para corregirlos todos de una vez.
 */
class OperacionRechazadaException extends RuntimeException {

    private final List<String> problemas;

    OperacionRechazadaException(String mensaje, List<String> problemas) {
        super(mensaje);
        this.problemas = List.copyOf(problemas);
    }

    List<String> getProblemas() {
        return problemas;
    }
}
