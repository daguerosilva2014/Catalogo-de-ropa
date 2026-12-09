package com.catalogoropa.catalogo;

/**
 * Dónde se guardan los archivos de las fotos (ADR 0004). En desarrollo es una carpeta local
 * ({@link AlmacenamientoLocal}); en producción será Cloudflare R2.
 */
public interface AlmacenamientoImagenes {

    void guardar(String clave, byte[] contenido);

    /** No falla si el archivo ya no existe. */
    void eliminar(String clave);
}
