package com.catalogoropa.seguridad;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.catalogoropa.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.password.PasswordEncoder;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({TestcontainersConfiguration.class, AltaAdministrador.class, ConfiguracionContrasenas.class})
class AltaAdministradorTest {

    private static final String CONTRASENA_VALIDA = "Clave123!";

    @Autowired
    private AltaAdministrador alta;

    @Autowired
    private AdministradorRepository administradores;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void creaLaCuentaConElCorreoNormalizadoYLaContrasenaHasheada() {
        alta.crear(" Admin@Ejemplo.com ", CONTRASENA_VALIDA);

        Administrador guardado = administradores.findByCorreo("admin@ejemplo.com").orElseThrow();
        assertThat(guardado.getHashContrasena())
                .isNotEqualTo(CONTRASENA_VALIDA)
                .startsWith("$2a$");
        assertThat(passwordEncoder.matches(CONTRASENA_VALIDA, guardado.getHashContrasena())).isTrue();
    }

    @Test
    void siYaExisteUnAdministradorNoCreaOtroNiModificaElExistente() {
        Administrador existente = alta.crear("admin@ejemplo.com", CONTRASENA_VALIDA);
        String hashOriginal = existente.getHashContrasena();

        assertThatThrownBy(() -> alta.crear("admin@ejemplo.com", "OtraClave456!"))
                .isInstanceOf(AltaAdministradorRechazadaException.class)
                .hasMessageContaining("Ya existe una cuenta de administrador");
        assertThatThrownBy(() -> alta.crear("otro@ejemplo.com", "OtraClave456!"))
                .isInstanceOf(AltaAdministradorRechazadaException.class);

        assertThat(administradores.count()).isEqualTo(1);
        assertThat(administradores.findByCorreo("admin@ejemplo.com").orElseThrow().getHashContrasena())
                .isEqualTo(hashOriginal);
    }

    @Test
    void rechazaUnaContrasenaQueNoCumpleLaPoliticaSinGuardarNada() {
        assertThatThrownBy(() -> alta.crear("admin@ejemplo.com", "corta"))
                .isInstanceOfSatisfying(AltaAdministradorRechazadaException.class, e ->
                        assertThat(e.getMotivos()).isEqualTo(PoliticaContrasena.incumplimientos("corta")));

        assertThat(administradores.count()).isZero();
    }

    @Test
    void rechazaUnCorreoConFormatoInvalidoSinGuardarNada() {
        for (String correo : new String[] {"", "sin-arroba.com", "admin@", "ad min@ejemplo.com", null}) {
            assertThatThrownBy(() -> alta.crear(correo, CONTRASENA_VALIDA))
                    .as("correo: %s", correo)
                    .isInstanceOf(AltaAdministradorRechazadaException.class)
                    .hasMessage("El correo no tiene un formato válido.");
        }
        assertThat(administradores.count()).isZero();
    }

    @Test
    void elMensajeDeErrorNoIncluyeLaContrasena() {
        assertThatThrownBy(() -> alta.crear("admin@ejemplo.com", "sinnumeros!"))
                .isInstanceOf(AltaAdministradorRechazadaException.class)
                .message().doesNotContain("sinnumeros!");
    }
}
