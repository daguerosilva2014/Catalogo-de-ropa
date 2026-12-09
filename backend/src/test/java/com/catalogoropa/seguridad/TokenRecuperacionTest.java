package com.catalogoropa.seguridad;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class TokenRecuperacionTest {

    private static final Instant CREADO = Instant.parse("2026-12-01T10:00:00Z");

    private final TokenRecuperacion token = new TokenRecuperacion(null, "hash", CREADO);

    @Test
    void estaVigenteHastaJustoAntesDeLos30Minutos() {
        assertThat(token.estaVigente(CREADO)).isTrue();
        assertThat(token.estaVigente(CREADO.plusSeconds(30 * 60 - 1))).isTrue();
        assertThat(token.estaVigente(CREADO.plusSeconds(30 * 60))).isFalse();
    }

    @Test
    void unaVezUsadoDejaDeEstarVigente() {
        token.marcarUsado(CREADO.plusSeconds(60));

        assertThat(token.estaVigente(CREADO.plusSeconds(120))).isFalse();
    }

    @Test
    void cadaTokenGeneradoEsDistintoYAptoParaUrl() {
        String primero = TokenRecuperacion.generarValor();
        String segundo = TokenRecuperacion.generarValor();

        assertThat(primero).hasSize(43).matches("[A-Za-z0-9_-]+").isNotEqualTo(segundo);
    }

    @Test
    void elHashEsSha256EnHexadecimalYNoContieneElToken() {
        String valor = TokenRecuperacion.generarValor();
        String hash = TokenRecuperacion.hashDe(valor);

        assertThat(hash).hasSize(64).matches("[0-9a-f]+").isEqualTo(TokenRecuperacion.hashDe(valor));
        assertThat(TokenRecuperacion.hashDe("abc"))
                .isEqualTo("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad");
    }
}
