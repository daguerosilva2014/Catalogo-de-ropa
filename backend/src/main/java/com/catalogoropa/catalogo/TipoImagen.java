package com.catalogoropa.catalogo;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Optional;

/**
 * Tipos de imagen admitidos. Se reconocen por la "firma" de los primeros bytes del archivo, porque la extensión
 * y el tipo que declara el navegador los puede cambiar cualquiera.
 */
enum TipoImagen {

    JPEG("image/jpeg", "jpg"),
    PNG("image/png", "png"),
    WEBP("image/webp", "webp");

    private static final byte[] FIRMA_JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF};
    private static final byte[] FIRMA_PNG = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'};
    // WebP: "RIFF", 4 bytes con el tamaño del archivo y "WEBP".
    private static final byte[] RIFF = "RIFF".getBytes(StandardCharsets.US_ASCII);
    private static final byte[] WEBP_MARCA = "WEBP".getBytes(StandardCharsets.US_ASCII);

    private final String tipoContenido;
    private final String extension;

    TipoImagen(String tipoContenido, String extension) {
        this.tipoContenido = tipoContenido;
        this.extension = extension;
    }

    static Optional<TipoImagen> detectar(byte[] contenido) {
        if (empiezaCon(contenido, 0, FIRMA_JPEG)) {
            return Optional.of(JPEG);
        }
        if (empiezaCon(contenido, 0, FIRMA_PNG)) {
            return Optional.of(PNG);
        }
        if (empiezaCon(contenido, 0, RIFF) && empiezaCon(contenido, 8, WEBP_MARCA)) {
            return Optional.of(WEBP);
        }
        return Optional.empty();
    }

    String tipoContenido() {
        return tipoContenido;
    }

    String extension() {
        return extension;
    }

    private static boolean empiezaCon(byte[] contenido, int desde, byte[] firma) {
        return contenido.length >= desde + firma.length
                && Arrays.equals(contenido, desde, desde + firma.length, firma, 0, firma.length);
    }
}
