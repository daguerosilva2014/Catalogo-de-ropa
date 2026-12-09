package com.catalogoropa.catalogo;

/** El archivo no es una imagen JPEG, PNG ni WebP. Se responde 415. */
class ImagenNoAdmitidaException extends RuntimeException {

    ImagenNoAdmitidaException() {
        super("La foto debe ser una imagen JPEG, PNG o WebP.");
    }
}
