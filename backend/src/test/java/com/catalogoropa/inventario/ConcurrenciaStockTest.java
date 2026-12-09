package com.catalogoropa.inventario;

import static org.assertj.core.api.Assertions.assertThat;

import com.catalogoropa.TestcontainersConfiguration;
import com.catalogoropa.catalogo.Producto;
import com.catalogoropa.catalogo.ProductoRepository;
import com.catalogoropa.catalogo.Talle;
import com.catalogoropa.catalogo.Variante;
import com.catalogoropa.catalogo.VarianteRepository;
import com.catalogoropa.catalogo.Variantes;
import com.catalogoropa.comun.ConflictoException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.IntStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

/**
 * Comprueba el bloqueo pesimista (ADR 0003) con operaciones realmente simultáneas, cada una en su propio hilo
 * y su propia transacción. Sin el bloqueo, dos operaciones leerían el mismo stock y una pisaría a la otra
 * ("actualización perdida").
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class ConcurrenciaStockTest {

    // Menos hilos que conexiones del pool (10 por defecto): ninguno queda esperando una conexión.
    private static final int OPERACIONES = 8;

    @Autowired
    private OperacionesDeStock operaciones;

    @Autowired
    private Variantes altaDeVariantes;

    @Autowired
    private ProductoRepository productos;

    @Autowired
    private VarianteRepository variantes;

    @Autowired
    private MovimientoStockRepository movimientos;

    private Variante variante;

    @BeforeEach
    void crearVariante() {
        Producto producto = productos.save(new Producto("Remera", null, null, null));
        variante = altaDeVariantes.crear(producto.getId(), Talle.M, "Negro", 0);
    }

    @AfterEach
    void limpiar() {
        movimientos.deleteAll();
        variantes.deleteAll();
        productos.deleteAll();
    }

    @Test
    void ingresosSimultaneosNoSePierden() throws Exception {
        ejecutarALaVez(IntStream.range(0, OPERACIONES)
                .<Callable<Object>>mapToObj(i -> () -> operaciones.registrarIngreso(variante.getId(), 1))
                .toList());

        assertThat(stockActual()).isEqualTo(OPERACIONES);
        // Cada ingreso vio el stock que dejó el anterior: los resultantes son 1, 2, ..., 8 sin repetirse.
        assertThat(movimientos.findAll()).extracting(MovimientoStock::getStockResultante)
                .containsExactlyInAnyOrderElementsOf(IntStream.rangeClosed(1, OPERACIONES).boxed().toList());
    }

    @Test
    void conAjustesEIngresosMezcladosElHistorialExplicaElStockFinal() throws Exception {
        List<Callable<Object>> tareas = new ArrayList<>();
        for (int i = 0; i < OPERACIONES; i++) {
            int cantidadFinal = i;
            tareas.add(i % 2 == 0
                    ? () -> operaciones.registrarIngreso(variante.getId(), 3)
                    : () -> intentarAjuste(cantidadFinal));
        }
        ejecutarALaVez(tareas);

        // Sumando los cambios de todos los movimientos se obtiene exactamente el stock guardado.
        int sumaDeCambios = movimientos.findAll().stream().mapToInt(MovimientoStock::getCambio).sum();
        assertThat(stockActual()).isEqualTo(sumaDeCambios).isGreaterThanOrEqualTo(0);
    }

    // Un ajuste puede coincidir con el stock del momento y ser rechazado: es un resultado válido.
    private Object intentarAjuste(int cantidadFinal) {
        try {
            return operaciones.registrarAjuste(variante.getId(), cantidadFinal, "Conteo");
        } catch (ConflictoException e) {
            return null;
        }
    }

    /** Lanza todas las tareas, las libera en el mismo instante y espera a que terminen (propagando errores). */
    private static void ejecutarALaVez(List<Callable<Object>> tareas) throws Exception {
        ExecutorService hilos = Executors.newFixedThreadPool(tareas.size());
        CountDownLatch largada = new CountDownLatch(1);
        try {
            List<Future<Object>> resultados = new ArrayList<>();
            for (Callable<Object> tarea : tareas) {
                resultados.add(hilos.submit(() -> {
                    largada.await();
                    return tarea.call();
                }));
            }
            largada.countDown();
            for (Future<Object> resultado : resultados) {
                resultado.get();
            }
        } finally {
            hilos.shutdownNow();
        }
    }

    private int stockActual() {
        return variantes.findById(variante.getId()).orElseThrow().getStock();
    }
}
