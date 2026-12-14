package com.catalogoropa.ventas;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.catalogoropa.TestcontainersConfiguration;
import com.catalogoropa.catalogo.Producto;
import com.catalogoropa.catalogo.ProductoRepository;
import com.catalogoropa.catalogo.Talle;
import com.catalogoropa.catalogo.Variante;
import com.catalogoropa.catalogo.VarianteRepository;
import com.catalogoropa.catalogo.Variantes;
import com.catalogoropa.comun.Telefono;
import com.catalogoropa.inventario.MovimientoStock;
import com.catalogoropa.inventario.MovimientoStockRepository;
import com.catalogoropa.inventario.TipoMovimiento;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class DevolucionIntegracionTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private Variantes altaDeVariantes;

    @Autowired
    private Ventas registroDeVentas;

    @Autowired
    private ProductoRepository productos;

    @Autowired
    private VarianteRepository variantes;

    @Autowired
    private MovimientoStockRepository movimientos;

    @Autowired
    private VentaRepository ventas;

    @Autowired
    private DevolucionRepository devoluciones;

    private Variante negroM;
    private Variante blancoS;
    private Venta venta;
    private ItemVenta itemNegro;
    private ItemVenta itemBlanco;

    @BeforeEach
    void venderPrendas() {
        Producto remera = productos.save(new Producto("Remera", null, null, new BigDecimal("20000.00")));
        negroM = altaDeVariantes.crear(remera.getId(), Talle.M, "Negro", 5);
        blancoS = altaDeVariantes.crear(remera.getId(), Talle.S, "Blanco", 2);
        venta = registroDeVentas.confirmar("Ana", new Telefono("+5491123456789"), CanalVenta.WHATSAPP, List.of(
                new Ventas.ItemSolicitado(negroM.getId(), 3), new Ventas.ItemSolicitado(blancoS.getId(), 1)));
        itemNegro = venta.getItems().get(0);
        itemBlanco = venta.getItems().get(1);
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
    void sinSesionNoSePuedeRegistrarUnaDevolucion() throws Exception {
        mvc.perform(post(rutaDevoluciones()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(devolucion(null, item(itemNegro, 1))))
                .andExpect(status().isUnauthorized());

        assertThat(devoluciones.count()).isZero();
    }

    @Test
    void unaDevolucionReponeElStockYRegistraElMovimientoConSuMotivo() throws Exception {
        registrar(devolucion("\"No le quedó bien\"", item(itemNegro, 2)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.items[0].devueltas").value(2))
                .andExpect(jsonPath("$.items[0].disponiblesParaDevolver").value(1))
                .andExpect(jsonPath("$.items[1].devueltas").value(0))
                .andExpect(jsonPath("$.devoluciones.length()").value(1))
                .andExpect(jsonPath("$.devoluciones[0].motivo").value("No le quedó bien"))
                .andExpect(jsonPath("$.devoluciones[0].items[0].itemVentaId").value(itemNegro.getId()))
                .andExpect(jsonPath("$.devoluciones[0].items[0].cantidad").value(2))
                // El total de la venta no cambia: no se registra el dinero devuelto.
                .andExpect(jsonPath("$.total").value(80000.00));

        assertThat(stock(negroM)).isEqualTo(4);
        assertThat(movimientos.findAll()).filteredOn(m -> m.getTipo() == TipoMovimiento.DEVOLUCION)
                .singleElement()
                .satisfies(m -> {
                    assertThat(m.getCambio()).isEqualTo(2);
                    assertThat(m.getStockResultante()).isEqualTo(4);
                    assertThat(m.getMotivo()).isEqualTo("Devolución de la venta n.º " + venta.getId()
                            + ": No le quedó bien");
                });
    }

    @Test
    void variasDevolucionesParcialesPuedenLlegarALoVendidoPeroNoSuperarlo() throws Exception {
        registrar(devolucion(null, item(itemNegro, 1))).andExpect(status().isCreated());
        registrar(devolucion(null, item(itemNegro, 2), item(itemBlanco, 1))).andExpect(status().isCreated());

        registrar(devolucion(null, item(itemNegro, 1), item(itemBlanco, 1)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("No se registró la devolución: revisá las cantidades."))
                .andExpect(jsonPath("$.errores").value(contains(
                        "Remera Negro talle M: se pueden devolver 0 unidades y se indicaron 1.",
                        "Remera Blanco talle S: se pueden devolver 0 unidades y se indicaron 1.")));

        assertThat(stock(negroM)).isEqualTo(5);
        assertThat(stock(blancoS)).isEqualTo(2);
        assertThat(devoluciones.count()).isEqualTo(2);
        mvc.perform(comoAdmin(get("/api/admin/ventas/" + venta.getId())))
                .andExpect(jsonPath("$.items[*].devueltas").value(contains(3, 1)))
                .andExpect(jsonPath("$.devoluciones.length()").value(2));
    }

    @Test
    void unMotivoVacioSeGuardaComoSinMotivo() throws Exception {
        registrar(devolucion("\"   \"", item(itemBlanco, 1)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.devoluciones[0].motivo").doesNotExist());

        assertThat(movimientos.findAll()).filteredOn(m -> m.getTipo() == TipoMovimiento.DEVOLUCION)
                .extracting(MovimientoStock::getMotivo)
                .containsExactly("Devolución de la venta n.º " + venta.getId());
    }

    @Test
    void validaLosDatosDeLaDevolucion() throws Exception {
        registrar(devolucion("\"" + "x".repeat(151) + "\""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.motivo").value("Debe tener como máximo 150 caracteres."))
                .andExpect(jsonPath("$.campos.items").value("Indicá al menos una prenda para devolver."));
        registrar(devolucion(null, item(itemNegro, 0)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos['items[0].cantidad']").value("Debe ser como mínimo 1."));
        registrar(devolucion(null, item(itemNegro, 1), item(itemNegro, 1)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.sinItemsRepetidos")
                        .value("Cada prenda puede aparecer una sola vez en la devolución."));

        assertThat(devoluciones.count()).isZero();
    }

    @Test
    void unItemDeOtraVentaDa404() throws Exception {
        Venta otra = registroDeVentas.confirmar("Bruno", new Telefono("+5491123456789"), CanalVenta.OTRO,
                List.of(new Ventas.ItemSolicitado(negroM.getId(), 1)));

        registrar(devolucion(null, item(otra.getItems().get(0), 1)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Una de las prendas no pertenece a esta venta."));
    }

    @Test
    void unaVentaInexistenteDa404() throws Exception {
        mvc.perform(comoAdmin(post("/api/admin/ventas/999999/devoluciones"))
                        .contentType(MediaType.APPLICATION_JSON).content(devolucion(null, item(itemNegro, 1))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("La venta no existe."));
    }

    private ResultActions registrar(String cuerpo) throws Exception {
        return mvc.perform(comoAdmin(post(rutaDevoluciones()))
                .contentType(MediaType.APPLICATION_JSON).content(cuerpo));
    }

    private String rutaDevoluciones() {
        return "/api/admin/ventas/" + venta.getId() + "/devoluciones";
    }

    /** motivo va como JSON literal: null o una cadena entre comillas. */
    private static String devolucion(String motivo, String... items) {
        return "{\"motivo\": %s, \"items\": [%s]}".formatted(motivo, String.join(", ", items));
    }

    private static String item(ItemVenta item, int cantidad) {
        return "{\"itemVentaId\": %d, \"cantidad\": %d}".formatted(item.getId(), cantidad);
    }

    private int stock(Variante variante) {
        return variantes.findById(variante.getId()).orElseThrow().getStock();
    }

    private static MockHttpServletRequestBuilder comoAdmin(MockHttpServletRequestBuilder solicitud) {
        return solicitud.with(user("admin@ejemplo.com").roles("ADMIN")).with(csrf());
    }
}
