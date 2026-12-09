package com.catalogoropa.seguridad;

import static org.assertj.core.api.Assertions.assertThat;

import com.catalogoropa.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

/**
 * El comando crear-admin arranca la aplicación sin servidor web. Esta prueba asegura que la
 * configuración siga siendo compatible con ese modo (por ejemplo, que ningún bean requiera HttpSecurity).
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@Import(TestcontainersConfiguration.class)
class ContextoSinServidorWebTest {

    @Autowired
    private AltaAdministrador alta;

    @Test
    void laAplicacionArrancaSinServidorWebYOfreceElAltaDeAdministrador() {
        assertThat(alta).isNotNull();
    }
}
