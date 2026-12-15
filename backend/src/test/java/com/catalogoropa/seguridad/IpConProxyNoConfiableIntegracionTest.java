package com.catalogoropa.seguridad;

import static org.assertj.core.api.Assertions.assertThat;

import com.catalogoropa.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

/**
 * Si el pedido no viene de un proxy de confianza, X-Forwarded-For se ignora: un cliente no puede cambiar la cabecera
 * en cada intento para saltearse el límite por IP. Aquí 127.0.0.1 deja de ser de confianza.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "server.forward-headers-strategy=native",
        "server.tomcat.remoteip.internal-proxies=10\\.0\\.0\\.1"})
@Import(TestcontainersConfiguration.class)
class IpConProxyNoConfiableIntegracionTest extends PedidosHttpReales {

    @Test
    void unaIpInventadaEnLaCabeceraNoEvitaElLimite() throws Exception {
        for (int i = 0; i < RecuperacionContrasena.MAXIMO_PEDIDOS_POR_IP; i++) {
            assertThat(solicitarRecuperacion("cliente" + i + "@ejemplo.com", "203.0.113." + i)).isEqualTo(202);
        }
        assertThat(solicitarRecuperacion("otro@ejemplo.com", "203.0.113.99")).isEqualTo(429);
    }
}
