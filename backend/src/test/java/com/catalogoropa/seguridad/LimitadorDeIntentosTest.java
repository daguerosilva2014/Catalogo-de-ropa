package com.catalogoropa.seguridad;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class LimitadorDeIntentosTest {

    private static final Duration VENTANA = Duration.ofMinutes(15);

    /** Reloj que solo avanza cuando la prueba lo indica. */
    private static class RelojDePrueba extends Clock {
        private Instant ahora = Instant.parse("2026-12-01T10:00:00Z");

        void avanzar(Duration tiempo) {
            ahora = ahora.plus(tiempo);
        }

        @Override
        public Instant instant() {
            return ahora;
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zona) {
            return this;
        }
    }

    private final RelojDePrueba reloj = new RelojDePrueba();
    private final LimitadorDeIntentos limitador = new LimitadorDeIntentos(3, VENTANA, reloj);

    @Test
    void permiteIntentarHastaAlcanzarElMaximoDeFallosYLuegoBloquea() {
        limitador.registrarFallo("clave");
        limitador.registrarFallo("clave");
        assertThat(limitador.tiempoDeEspera("clave")).isZero();

        limitador.registrarFallo("clave");

        assertThat(limitador.tiempoDeEspera("clave")).isEqualTo(VENTANA);
    }

    @Test
    void elTiempoDeEsperaTerminaCuandoVenceElFalloMasAntiguo() {
        limitador.registrarFallo("clave");
        reloj.avanzar(Duration.ofMinutes(5));
        limitador.registrarFallo("clave");
        limitador.registrarFallo("clave");

        assertThat(limitador.tiempoDeEspera("clave")).isEqualTo(Duration.ofMinutes(10));

        reloj.avanzar(Duration.ofMinutes(10));
        assertThat(limitador.tiempoDeEspera("clave")).isZero();
    }

    @Test
    void laVentanaEsDeslizanteLosFallosVencenDeAUnoYNoTodosJuntos() {
        limitador.registrarFallo("clave");          // 10:00
        reloj.avanzar(Duration.ofMinutes(10));
        limitador.registrarFallo("clave");          // 10:10
        limitador.registrarFallo("clave");          // 10:10 → bloqueada hasta 10:15

        reloj.avanzar(Duration.ofMinutes(5));       // 10:15: vence solo el primero
        assertThat(limitador.tiempoDeEspera("clave")).isZero();

        limitador.registrarFallo("clave");          // vuelve a haber 3 fallos en la ventana
        assertThat(limitador.tiempoDeEspera("clave")).isEqualTo(Duration.ofMinutes(10));
    }

    @Test
    void lasClavesSonIndependientesYReiniciarBorraSoloUna() {
        for (int i = 0; i < 3; i++) {
            limitador.registrarFallo("a");
            limitador.registrarFallo("b");
        }

        limitador.reiniciar("a");

        assertThat(limitador.tiempoDeEspera("a")).isZero();
        assertThat(limitador.tiempoDeEspera("b")).isPositive();
        assertThat(limitador.tiempoDeEspera("c")).isZero();
    }

    @Test
    void alSuperarElLimiteDeClavesBorraLasQueSoloTienenFallosVencidos() {
        for (int i = 0; i <= LimitadorDeIntentos.CLAVES_ANTES_DE_LIMPIAR; i++) {
            limitador.registrarFallo("vieja-" + i);
        }
        reloj.avanzar(VENTANA.plusSeconds(1));

        limitador.registrarFallo("nueva");

        assertThat(limitador.clavesRegistradas()).isEqualTo(1);
    }
}
