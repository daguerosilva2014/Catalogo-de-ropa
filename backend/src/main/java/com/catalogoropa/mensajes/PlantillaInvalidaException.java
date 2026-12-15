package com.catalogoropa.mensajes;

/** El texto de una plantilla no cumple sus reglas (marcadores faltantes o desconocidos). Se responde 400. */
class PlantillaInvalidaException extends RuntimeException {

    PlantillaInvalidaException(String mensaje) {
        super(mensaje);
    }
}
