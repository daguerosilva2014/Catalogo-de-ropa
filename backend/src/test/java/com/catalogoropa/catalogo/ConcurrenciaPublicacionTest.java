package com.catalogoropa.catalogo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.catalogoropa.TestcontainersConfiguration;
import java.math.BigDecimal;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Publicar mientras otra transacción elimina la última foto de un color. Sin el bloqueo de la prenda, la
 * publicación leería la foto todavía no eliminada (la otra transacción no confirmó) y publicaría una prenda
 * que un instante después queda incompleta.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class ConcurrenciaPublicacionTest {

    @Autowired
    private Publicacion publicacion;

    @Autowired
    private TransactionTemplate transaccion;

    @Autowired
    private ProductoRepository productos;

    @Autowired
    private CategoriaRepository categorias;

    @Autowired
    private VarianteRepository variantes;

    @Autowired
    private FotoRepository fotos;

    private Producto remera;
    private Foto unicaFoto;

    @BeforeEach
    void crearPrendaCompleta() {
        Categoria remeras = categorias.save(new Categoria("Remeras"));
        remera = productos.save(new Producto("Remera", "Algodón", remeras, new BigDecimal("1000")));
        variantes.save(new Variante(remera, Talle.M, "Negro"));
        unicaFoto = fotos.save(new Foto(remera, "Negro", "negra.jpg", "image/jpeg"));
    }

    @AfterEach
    void limpiar() {
        fotos.deleteAll();
        variantes.deleteAll();
        productos.deleteAll();
        categorias.deleteAll();
    }

    @Test
    void publicarEsperaAQueTermineLaEliminacionYVeLaPrendaIncompleta() throws Exception {
        ExecutorService otroHilo = Executors.newSingleThreadExecutor();
        try {
            Future<?> publicar = transaccion.execute(estado -> {
                // Esta transacción bloquea la prenda y elimina su única foto, pero todavía no confirma.
                publicacion.bloquear(remera.getId());
                fotos.deleteById(unicaFoto.getId());
                fotos.flush();

                Future<?> enCurso = otroHilo.submit(() -> publicacion.publicar(remera.getId()));
                // La publicación queda esperando el bloqueo de la prenda.
                assertThatThrownBy(() -> enCurso.get(500, TimeUnit.MILLISECONDS))
                        .isInstanceOf(TimeoutException.class);
                return enCurso;
            });
            // Al confirmar la eliminación, la publicación continúa y ve que falta la foto.
            assertThatThrownBy(() -> publicar.get(10, TimeUnit.SECONDS))
                    .isInstanceOf(ExecutionException.class)
                    .hasCauseInstanceOf(PublicacionIncompletaException.class);
            assertThat(productos.findById(remera.getId()).orElseThrow().getEstado())
                    .isEqualTo(EstadoPublicacion.BORRADOR);
        } finally {
            otroHilo.shutdownNow();
        }
    }
}
