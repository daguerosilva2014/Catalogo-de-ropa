package com.catalogoropa.seguridad;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.catalogoropa.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(TestcontainersConfiguration.class)
class AdministradorRepositoryTest {

    @Autowired
    private AdministradorRepository repositorio;

    @Test
    void guardaElAdministradorYLoEncuentraPorCorreoNormalizado() {
        repositorio.saveAndFlush(new Administrador("  Admin@Ejemplo.com ", "hash"));

        var encontrado = repositorio.findByCorreo(Administrador.normalizarCorreo("ADMIN@ejemplo.com"));

        assertThat(encontrado).hasValueSatisfying(admin -> {
            assertThat(admin.getId()).isNotNull();
            assertThat(admin.getCorreo()).isEqualTo("admin@ejemplo.com");
            assertThat(admin.getVersionCredenciales()).isZero();
            assertThat(admin.getCreadoEn()).isNotNull();
        });
    }

    @Test
    void noEncuentraUnCorreoInexistente() {
        assertThat(repositorio.findByCorreo("nadie@ejemplo.com")).isEmpty();
    }

    @Test
    void laBaseRechazaDosAdministradoresConElMismoCorreo() {
        repositorio.saveAndFlush(new Administrador("admin@ejemplo.com", "hash"));

        assertThatThrownBy(() -> repositorio.saveAndFlush(new Administrador("ADMIN@ejemplo.com", "otro")))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
