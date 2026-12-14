package com.catalogoropa.ventas;

import static org.assertj.core.api.Assertions.assertThat;

import com.catalogoropa.TestcontainersConfiguration;
import com.catalogoropa.catalogo.Producto;
import com.catalogoropa.catalogo.ProductoRepository;
import com.catalogoropa.catalogo.Talle;
import com.catalogoropa.catalogo.Variante;
import com.catalogoropa.catalogo.VarianteRepository;
import com.catalogoropa.catalogo.Variantes;
import com.catalogoropa.comun.Telefono;
import com.catalogoropa.inventario.MovimientoStockRepository;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

/**
 * Ventas realmente simultáneas, cada una en su hilo y su transacción (ADR 0003). Sin el bloqueo de las variantes,
 * varias ventas leerían el mismo stock disponible y se venderían más unidades de las que hay.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class ConcurrenciaVentaTest {

    // Menos hilos que conexiones del pool (10 por defecto): ninguno queda esperando una conexión.
    private static final int VENTAS = 8;
    private static final Telefono TELEFONO = new Telefono("+5491123456789");

    @Autowired
    private Ventas registroDeVentas;

    @Autowired
    private Variantes altaDeVariantes;

    @Autowired
    private ProductoRepository productos;

    @Autowired
    private VarianteRepository variantes;

    @Autowired
    private MovimientoStockRepository movimientos;

    @Autowired
    private VentaRepository ventas;

    private Producto remera;

    @BeforeEach
    void crearPrenda() {
        remera = productos.save(new Producto("Remera", null, null, new BigDecimal("20000.00")));
    }

    @AfterEach
    void limpiar() {
        ventas.deleteAll();
        movimientos.deleteAll();
        variantes.deleteAll();
        productos.deleteAll();
    }

    @Test
    void laUltimaUnidadSeVendeUnaSolaVez() throws Exception {
        Variante ultima = altaDeVariantes.crear(remera.getId(), Talle.M, "Negro", 1);

        List<Callable<Boolean>> tareas = new ArrayList<>();
        for (int i = 0; i < VENTAS; i++) {
            tareas.add(() -> intentarVender(List.of(new Ventas.ItemSolicitado(ultima.getId(), 1))));
        }
        List<Boolean> resultados = ejecutarALaVez(tareas);

        assertThat(resultados).filteredOn(confirmada -> confirmada).hasSize(1);
        assertThat(ventas.count()).isEqualTo(1);
        assertThat(variantes.findById(ultima.getId()).orElseThrow().getStock()).isZero();
    }

    @Test
    void ventasConLasMismasVariantesEnDistintoOrdenNoSeBloqueanMutuamente() throws Exception {
        Variante negro = altaDeVariantes.crear(remera.getId(), Talle.M, "Negro", VENTAS);
        Variante blanco = altaDeVariantes.crear(remera.getId(), Talle.M, "Blanco", VENTAS);

        // La mitad pide negro y después blanco; la otra mitad, al revés. Si cada venta bloqueara en el orden
        // recibido, dos de ellas podrían esperarse entre sí (PostgreSQL cortaría una con un error de deadlock).
        List<Callable<Boolean>> tareas = new ArrayList<>();
        for (int i = 0; i < VENTAS; i++) {
            Ventas.ItemSolicitado deNegro = new Ventas.ItemSolicitado(negro.getId(), 1);
            Ventas.ItemSolicitado deBlanco = new Ventas.ItemSolicitado(blanco.getId(), 1);
            List<Ventas.ItemSolicitado> items = i % 2 == 0 ? List.of(deNegro, deBlanco) : List.of(deBlanco, deNegro);
            tareas.add(() -> intentarVender(items));
        }
        List<Boolean> resultados = ejecutarALaVez(tareas);

        assertThat(resultados).containsOnly(true);
        assertThat(variantes.findById(negro.getId()).orElseThrow().getStock()).isZero();
        assertThat(variantes.findById(blanco.getId()).orElseThrow().getStock()).isZero();
    }

    // Una venta rechazada por falta de stock es un resultado válido; cualquier otro error hace fallar la prueba.
    private boolean intentarVender(List<Ventas.ItemSolicitado> items) {
        try {
            registroDeVentas.confirmar("Ana", TELEFONO, CanalVenta.WHATSAPP, items);
            return true;
        } catch (VentaRechazadaException e) {
            return false;
        }
    }

    /** Lanza todas las tareas, las libera en el mismo instante y devuelve sus resultados (propagando errores). */
    private static <T> List<T> ejecutarALaVez(List<Callable<T>> tareas) throws Exception {
        ExecutorService hilos = Executors.newFixedThreadPool(tareas.size());
        CountDownLatch largada = new CountDownLatch(1);
        try {
            List<Future<T>> pendientes = new ArrayList<>();
            for (Callable<T> tarea : tareas) {
                pendientes.add(hilos.submit(() -> {
                    largada.await();
                    return tarea.call();
                }));
            }
            largada.countDown();
            List<T> resultados = new ArrayList<>();
            for (Future<T> pendiente : pendientes) {
                resultados.add(pendiente.get());
            }
            return resultados;
        } finally {
            hilos.shutdownNow();
        }
    }
}
