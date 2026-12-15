package com.catalogoropa.seguridad;

import static org.assertj.core.api.Assertions.assertThat;

import com.catalogoropa.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

/** Con el proxy en una dirección interna (127.0.0.1), cada cliente tiene su propio límite de intentos. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "server.forward-headers-strategy=native")
@Import(TestcontainersConfiguration.class)
class IpDetrasDeProxyIntegracionTest extends PedidosHttpReales {

    @Test
    void elLimitePorIpSeAplicaAlClienteYNoAlProxy() throws Exception {
        for (int i = 0; i < RecuperacionContrasena.MAXIMO_PEDIDOS_POR_IP; i++) {
            // Un correo distinto por pedido, para no llegar al límite por correo.
            assertThat(solicitarRecuperacion("cliente" + i + "@ejemplo.com", "203.0.113.10")).isEqualTo(202);
        }
        assertThat(solicitarRecuperacion("otro@ejemplo.com", "203.0.113.10")).isEqualTo(429);

        // Otro cliente que llega por el mismo proxy no queda bloqueado.
        assertThat(solicitarRecuperacion("otro@ejemplo.com", "203.0.113.20")).isEqualTo(202);
    }
}
