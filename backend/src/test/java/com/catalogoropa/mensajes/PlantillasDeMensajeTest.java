package com.catalogoropa.mensajes;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.Test;

class PlantillasDeMensajeTest {

    @Test
    void reemplazaCadaMarcadorAunqueSeRepita() {
        String texto = PlantillasDeMensaje.reemplazar("{nombre}: {total}. Gracias, {nombre}.",
                Map.of("nombre", "Ana", "total", "$ 100,00"));

        assertThat(texto).isEqualTo("Ana: $ 100,00. Gracias, Ana.");
    }

    @Test
    void noVuelveAInterpretarLosValoresInsertados() {
        // Si se reemplazara marcador por marcador, el nombre "{total}" terminaría convertido en el total.
        String texto = PlantillasDeMensaje.reemplazar("Soy {nombre}. Total: {total}",
                Map.of("nombre", "{total}", "total", "$ 100,00"));

        assertThat(texto).isEqualTo("Soy {total}. Total: $ 100,00");
    }

    @Test
    void insertaLiteralmenteLosSignosQueLasExpresionesRegularesInterpretan() {
        // En Matcher.replaceAll, "$1" y "\" tienen significado especial: sin quoteReplacement, esto falla.
        String texto = PlantillasDeMensaje.reemplazar("{nombre}", Map.of("nombre", "Ana $1 \\ Pérez"));

        assertThat(texto).isEqualTo("Ana $1 \\ Pérez");
    }

    @Test
    void dejaIgualUnMarcadorSinValor() {
        assertThat(PlantillasDeMensaje.reemplazar("Hola {nombre}", Map.of())).isEqualTo("Hola {nombre}");
    }
}
