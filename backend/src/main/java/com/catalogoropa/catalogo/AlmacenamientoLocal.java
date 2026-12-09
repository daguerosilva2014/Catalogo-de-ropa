package com.catalogoropa.catalogo;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Guarda las fotos en una carpeta del servidor. Sirve para desarrollo; en producción se usará R2. */
@Component
class AlmacenamientoLocal implements AlmacenamientoImagenes {

    private final Path directorio;

    AlmacenamientoLocal(@Value("${app.imagenes.directorio}") Path directorio) throws IOException {
        this.directorio = Files.createDirectories(directorio);
    }

    @Override
    public void guardar(String clave, byte[] contenido) {
        try {
            // CREATE_NEW: nunca se pisa un archivo existente.
            Files.write(directorio.resolve(clave), contenido, StandardOpenOption.CREATE_NEW);
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo guardar la imagen " + clave, e);
        }
    }

    @Override
    public void eliminar(String clave) {
        try {
            Files.deleteIfExists(directorio.resolve(clave));
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo borrar la imagen " + clave, e);
        }
    }
}
