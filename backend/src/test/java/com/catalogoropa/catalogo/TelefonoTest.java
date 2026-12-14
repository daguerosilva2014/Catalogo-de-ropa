package com.catalogoropa.catalogo;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class TelefonoTest {

    @ParameterizedTest
    @ValueSource(strings = {
            "1123456789",
            "11 2345-6789",
            "(011) 2345-6789",
            "011 2345 6789",
            "+54 9 11 2345 6789",
            "+5491123456789",
    })
    void normalizaLosFormatosAdmitidos(String ingresado) {
        assertThat(Telefono.desde(ingresado)).contains(new Telefono("+5491123456789"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "351 234 5678",
            "0351 234-5678",
    })
    void admiteCodigosDeAreaDeDistintoLargo(String ingresado) {
        assertThat(Telefono.desde(ingresado)).contains(new Telefono("+5493512345678"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            // Con el 15: no se puede saber dónde termina el código de área.
            "11 15 2345 6789",
            "0351 15 234 5678",
            // Largo incorrecto.
            "2345 6789",
            "11 2345 67890",
            // Prefijo internacional sin el 9 o de otro país.
            "+54 11 2345 6789",
            "+1 212 555 1234",
            // Letras, otros separadores o vacío.
            "11 2345 678a",
            "11.2345.6789",
            "",
            "   ",
    })
    void rechazaLosFormatosNoAdmitidos(String ingresado) {
        assertThat(Telefono.desde(ingresado)).isEmpty();
    }

    @Test
    void rechazaUnValorNulo() {
        assertThat(Telefono.desde(null)).isEmpty();
    }
}
