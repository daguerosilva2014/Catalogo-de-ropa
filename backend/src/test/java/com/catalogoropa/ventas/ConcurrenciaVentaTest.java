package com.catalogoropa.ventas;

import static org.assertj.core.api.Assertions.assertThat;

import com.catalogoropa.TestcontainersConfiguration;
import com.catalogoropa.catalogo.Producto;
import com.catalogoropa.catalogo.ProductoRepository;
import com.catalogoropa.catalogo.Talle;
import com.catalogoropa.catalogo.Variante;
import com.catalogoropa.catalogo.VarianteRepository;
import com.catalogoropa.catalogo.Variantes;
import com.catalogoropa.comun.ConflictoException;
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
 * Ventas y devoluciones realmente simultáneas, cada una en su hilo y su transacción (ADR 0003 y 0005). Sin los bloqueos,
 * varias operaciones leerían los mismos datos y se venderían o devolverían más unidades de las posibles.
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

    @Autowired
    private Devoluciones registroDeDevoluciones;

    @Autowired
    private DevolucionRepository devoluciones;

    @Autowired
    private Anulaciones registroDeAnulaciones;

    private Producto remera;

    @BeforeEach
    void crearPrenda() {
        remera = productos.save(new Producto("Remera", null, null, new BigDecimal("20000.00")));
    }

    @AfterEach
    void limpiar() {
        devoluciones.deleteAll();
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

    @Test
    void unaUnidadVendidaSeDevuelveUnaSolaVez() throws Exception {
        Variante negro = altaDeVariantes.crear(remera.getId(), Talle.M, "Negro", 3);
        Venta venta = registroDeVentas.confirmar("Ana", TELEFONO, CanalVenta.WHATSAPP,
                List.of(new Ventas.ItemSolicitado(negro.getId(), 1)));
        Long itemId = venta.getItems().get(0).getId();

        // Por ejemplo, un doble envío desde el panel. Sin el bloqueo de la venta, todas leerían "0 devueltas"
        // y se aceptarían: el stock subiría más de lo que se vendió.
        List<Callable<Boolean>> tareas = new ArrayList<>();
        for (int i = 0; i < VENTAS; i++) {
            tareas.add(() -> intentarDevolver(venta.getId(), itemId));
        }
        List<Boolean> resultados = ejecutarALaVez(tareas);

        assertThat(resultados).filteredOn(aceptada -> aceptada).hasSize(1);
        assertThat(devoluciones.count()).isEqualTo(1);
        assertThat(variantes.findById(negro.getId()).orElseThrow().getStock()).isEqualTo(3);
    }

    @Test
    void devolucionesYAnulacionesSimultaneasNoReponenMasDeLoVendido() throws Exception {
        Variante negro = altaDeVariantes.crear(remera.getId(), Talle.M, "Negro", 3);
        Venta venta = registroDeVentas.confirmar("Ana", TELEFONO, CanalVenta.WHATSAPP,
                List.of(new Ventas.ItemSolicitado(negro.getId(), 1)));
        Long itemId = venta.getItems().get(0).getId();

        List<Callable<Boolean>> tareas = new ArrayList<>();
        for (int i = 0; i < VENTAS; i++) {
            if (i % 2 == 0) {
                tareas.add(() -> intentarDevolver(venta.getId(), itemId));
            } else {
                tareas.add(() -> intentarAnular(venta.getId(), itemId));
            }
        }
        ejecutarALaVez(tareas);

        // Se vendió una unidad: entre devoluciones y anulación, vuelve como máximo una.
        assertThat(variantes.findById(negro.getId()).orElseThrow().getStock()).isEqualTo(3);
    }

    // Si ya se devolvió la unidad, la anulación pide reponer más de lo posible; si ya se anuló, se rechaza.
    private boolean intentarAnular(Long ventaId, Long itemId) {
        try {
            registroDeAnulaciones.anular(ventaId, List.of(new Anulaciones.Reposicion(itemId, 1)));
            return true;
        } catch (OperacionRechazadaException | ConflictoException e) {
            return false;
        }
    }

    private boolean intentarDevolver(Long ventaId, Long itemId) {
        try {
            registroDeDevoluciones.registrar(ventaId, null, List.of(new Devoluciones.ItemDevuelto(itemId, 1)));
            return true;
        } catch (OperacionRechazadaException | ConflictoException e) {
            return false;
        }
    }

    // Una venta rechazada por falta de stock es un resultado válido; cualquier otro error hace fallar la prueba.
    private boolean intentarVender(List<Ventas.ItemSolicitado> items) {
        try {
            registroDeVentas.confirmar("Ana", TELEFONO, CanalVenta.WHATSAPP, items);
            return true;
        } catch (OperacionRechazadaException e) {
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
