package com.catalogoropa.seguridad;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class DatosDeRegistroTest {

    @ParameterizedTest
    @CsvSource(nullValues = "NULL", value = {
            "admin@ejemplo.com,   a***@ejemplo.com",
            "a@ejemplo.com,       a***@ejemplo.com",
            "sin-arroba,          ***",
            "@ejemplo.com,        ***",
            "NULL,                ***"
    })
    void enmascaraElCorreoDejandoSoloLaPrimeraLetraYElDominio(String correo, String esperado) {
        assertThat(DatosDeRegistro.correoEnmascarado(correo)).isEqualTo(esperado);
    }

    @ParameterizedTest
    @CsvSource({
            "'a@x.com\nINFO falso', a***@x.comINFO falso",
            "'a@x.com\r b',     a***@x.comb"
    })
    void eliminaLosSaltosDeLineaParaQueNoSePuedanInventarLineasEnElLog(String correo, String esperado) {
        assertThat(DatosDeRegistro.correoEnmascarado(correo)).isEqualTo(esperado);
    }
}
