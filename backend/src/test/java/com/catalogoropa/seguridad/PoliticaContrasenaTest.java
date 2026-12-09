package com.catalogoropa.seguridad;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class PoliticaContrasenaTest {

    @ParameterizedTest
    @ValueSource(strings = {
            "Clave123!",        // caso típico
            "Ab1!efgh",         // exactamente 8 caracteres
            "Ñandú 2024 #",     // mayúscula y minúscula con acento; los espacios se permiten
            "contraseña Larga 9 _"
    })
    void aceptaContrasenasQueCumplenTodasLasReglas(String contrasena) {
        assertThat(PoliticaContrasena.incumplimientos(contrasena)).isEmpty();
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "Ab1!efg     | Debe tener al menos 8 caracteres.",
            "clave123!   | Debe incluir una letra mayúscula.",
            "CLAVE123!   | Debe incluir una letra minúscula.",
            "Claveabc!   | Debe incluir un número.",
            "Clave1234   | Debe incluir un carácter especial (por ejemplo ! @ # -).",
            "'Clave 1234'| Debe incluir un carácter especial (por ejemplo ! @ # -)."
    })
    void informaLaReglaIncumplida(String contrasena, String errorEsperado) {
        assertThat(PoliticaContrasena.incumplimientos(contrasena)).containsExactly(errorEsperado);
    }

    @Test
    void aceptaHasta64CaracteresYRechaza65() {
        String con64 = "Aa1!" + "x".repeat(60);

        assertThat(PoliticaContrasena.incumplimientos(con64)).isEmpty();
        assertThat(PoliticaContrasena.incumplimientos(con64 + "x"))
                .containsExactly("Debe tener como máximo 64 caracteres.");
    }

    @Test
    void rechazaContrasenasQueSuperan72BytesAunqueTenganMenosDe64Caracteres() {
        // La "ñ" ocupa 2 bytes en UTF-8: 4 + 34 * 2 = 72 bytes con solo 38 caracteres.
        String con72Bytes = "Aa1!" + "ñ".repeat(34);

        assertThat(PoliticaContrasena.incumplimientos(con72Bytes)).isEmpty();
        assertThat(PoliticaContrasena.incumplimientos(con72Bytes + "ñ"))
                .containsExactly("Es demasiado larga: usá menos acentos, símbolos o emojis.");
    }

    @Test
    void cuentaLosEmojisComoUnSoloCaracter() {
        // "😀" son dos char en Java pero un solo carácter para el usuario; aquí 7 caracteres en total.
        assertThat(PoliticaContrasena.incumplimientos("Ab1😀efg"))
                .containsExactly("Debe tener al menos 8 caracteres.");
    }

    @ParameterizedTest
    @NullAndEmptySource
    void informaTodasLasReglasCuandoNoHayContrasena(String contrasena) {
        assertThat(PoliticaContrasena.incumplimientos(contrasena)).hasSize(5);
    }
}
