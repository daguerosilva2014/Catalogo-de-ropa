package com.catalogoropa.catalogo;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class TipoImagenTest {

    static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 0x10};
    static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n', 0, 0, 0, 0x0D};
    static final byte[] WEBP = "RIFF$\0\0\0WEBPVP8 ".getBytes(StandardCharsets.ISO_8859_1);

    @Test
    void reconoceLosTiposAdmitidosPorSuContenido() {
        assertThat(TipoImagen.detectar(JPEG)).contains(TipoImagen.JPEG);
        assertThat(TipoImagen.detectar(PNG)).contains(TipoImagen.PNG);
        assertThat(TipoImagen.detectar(WEBP)).contains(TipoImagen.WEBP);
    }

    @Test
    void rechazaOtrosContenidos() {
        // Un GIF, un texto y un RIFF que no es WebP (por ejemplo, un audio WAV).
        assertThat(TipoImagen.detectar("GIF89a".getBytes(StandardCharsets.US_ASCII))).isEmpty();
        assertThat(TipoImagen.detectar("no soy una imagen".getBytes(StandardCharsets.UTF_8))).isEmpty();
        assertThat(TipoImagen.detectar("RIFF\0\0\0\0WAVEfmt ".getBytes(StandardCharsets.ISO_8859_1))).isEmpty();
    }

    @Test
    void unArchivoVacioOMasCortoQueLaFirmaNoEsUnaImagen() {
        assertThat(TipoImagen.detectar(new byte[0])).isEmpty();
        assertThat(TipoImagen.detectar(new byte[] {(byte) 0xFF, (byte) 0xD8})).isEmpty();
        assertThat(TipoImagen.detectar("RIFF\0\0\0\0WE".getBytes(StandardCharsets.ISO_8859_1))).isEmpty();
    }
}
