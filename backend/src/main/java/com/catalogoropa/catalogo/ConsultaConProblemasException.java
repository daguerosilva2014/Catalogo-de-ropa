package com.catalogoropa.catalogo;

import java.util.List;

/** El carrito tiene ítems no disponibles, sin unidades suficientes o con el precio cambiado. */
class ConsultaConProblemasException extends RuntimeException {

    private final List<ConsultasWhatsapp.Problema> problemas;

    ConsultaConProblemasException(List<ConsultasWhatsapp.Problema> problemas) {
        super("La consulta tiene problemas en el carrito");
        this.problemas = problemas;
    }

    List<ConsultasWhatsapp.Problema> getProblemas() {
        return problemas;
    }
}
