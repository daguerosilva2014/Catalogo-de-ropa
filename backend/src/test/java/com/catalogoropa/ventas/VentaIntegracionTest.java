package com.catalogoropa.ventas;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.hamcrest.Matchers.containsInAnyOrder;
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
import com.jayway.jsonpath.JsonPath;
import java.math.BigDecimal;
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
class VentaIntegracionTest {

    @Autowired
    private MockMvc mvc;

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
    private Variante negroM;
    private Variante blancoS;

    @BeforeEach
    void crearVariantes() {
        // La prenda queda en borrador: igual se puede vender (por ejemplo, en una venta presencial).
        remera = productos.save(new Producto("Remera", null, null, new BigDecimal("20000.00")));
        negroM = altaDeVariantes.crear(remera.getId(), Talle.M, "Negro", 5);
        blancoS = altaDeVariantes.crear(remera.getId(), Talle.S, "Blanco", 1);
    }

    @AfterEach
    void limpiar() {
        ventas.deleteAll();
        movimientos.deleteAll();
        variantes.deleteAll();
        productos.deleteAll();
    }

    @Test
    void sinSesionNoSePuedeRegistrarUnaVenta() throws Exception {
        mvc.perform(post("/api/admin/ventas").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(venta(item(negroM, 1))))
                .andExpect(status().isUnauthorized());

        assertThat(ventas.count()).isZero();
    }

    @Test
    void unaVentaDescuentaElStockYRegistraLosMovimientos() throws Exception {
        String respuesta = registrar(venta(item(negroM, 2), item(blancoS, 1)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.compradorNombre").value("Ana Pérez"))
                .andExpect(jsonPath("$.compradorTelefono").value("+5491123456789"))
                .andExpect(jsonPath("$.canal").value("WHATSAPP"))
                .andExpect(jsonPath("$.estado").value("CONFIRMADA"))
                .andExpect(jsonPath("$.total").value(60000.00))
                .andExpect(jsonPath("$.items[0].prenda").value("Remera"))
                .andExpect(jsonPath("$.items[0].color").value("Negro"))
                .andExpect(jsonPath("$.items[0].cantidad").value(2))
                .andExpect(jsonPath("$.items[0].precioUnitario").value(20000.00))
                .andExpect(jsonPath("$.items[0].subtotal").value(40000.00))
                .andReturn().getResponse().getContentAsString();
        long ventaId = ((Number) JsonPath.read(respuesta, "$.id")).longValue();

        assertThat(stock(negroM)).isEqualTo(3);
        assertThat(stock(blancoS)).isZero();
        assertThat(movimientos.findAll()).filteredOn(m -> m.getTipo() == TipoMovimiento.VENTA)
                .extracting(MovimientoStock::getCambio, MovimientoStock::getStockResultante, MovimientoStock::getMotivo)
                .containsExactlyInAnyOrder(
                        tuple(-2, 3, "Venta n.º " + ventaId),
                        tuple(-1, 0, "Venta n.º " + ventaId));
    }

    @Test
    void sinStockSuficienteNoSeConfirmaNingunaParteDeLaVenta() throws Exception {
        Producto buzo = productos.save(new Producto("Buzo", null, null, new BigDecimal("50000.00")));
        Variante grisL = altaDeVariantes.crear(buzo.getId(), Talle.L, "Gris", 0);

        registrar(venta(item(negroM, 1), item(blancoS, 2), item(grisL, 1)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("No se registró la venta: revisá las prendas indicadas."))
                .andExpect(jsonPath("$.errores").value(containsInAnyOrder(
                        "Remera Blanco talle S: hay 1 unidad disponible y se quieren vender 2.",
                        "Buzo Gris talle L: hay 0 unidades disponibles y se quieren vender 1.")));

        assertThat(stock(negroM)).isEqualTo(5);
        assertThat(stock(blancoS)).isEqualTo(1);
        assertThat(ventas.count()).isZero();
        assertThat(movimientos.findAll()).noneMatch(m -> m.getTipo() == TipoMovimiento.VENTA);
    }

    @Test
    void unaPrendaSinPrecioNoSePuedeVender() throws Exception {
        Producto borrador = productos.save(new Producto("Campera", null, null, null));
        Variante azulM = altaDeVariantes.crear(borrador.getId(), Talle.M, "Azul", 3);

        registrar(venta(item(azulM, 1)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errores[0]").value("Campera Azul talle M: la prenda no tiene precio."));

        assertThat(stock(azulM)).isEqualTo(3);
    }

    @Test
    void losDatosHistoricosNoCambianAlModificarLaPrenda() throws Exception {
        String respuesta = registrar(venta(item(negroM, 1))).andReturn().getResponse().getContentAsString();
        long ventaId = ((Number) JsonPath.read(respuesta, "$.id")).longValue();

        Producto modificada = productos.findById(remera.getId()).orElseThrow();
        modificada.modificar("Remera oversize", null, null, new BigDecimal("25000.00"));
        productos.save(modificada);
        Variante renombrada = variantes.findById(negroM.getId()).orElseThrow();
        renombrada.renombrarColor("Negro azabache");
        variantes.save(renombrada);

        mvc.perform(comoAdmin(get("/api/admin/ventas/" + ventaId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].prenda").value("Remera"))
                .andExpect(jsonPath("$.items[0].color").value("Negro"))
                .andExpect(jsonPath("$.items[0].precioUnitario").value(20000.00))
                .andExpect(jsonPath("$.total").value(20000.00));
    }

    @Test
    void validaLosDatosDeLaVenta() throws Exception {
        registrar("""
                {"compradorNombre": " ", "compradorTelefono": "123", "canal": "WHATSAPP", "items": []}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.compradorNombre").value("Completá este dato."))
                .andExpect(jsonPath("$.campos.compradorTelefono").value(Telefono.MENSAJE_FORMATO))
                .andExpect(jsonPath("$.campos.items").value("La venta debe tener entre 1 y 50 prendas."));

        registrar(venta(item(negroM, 0)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos['items[0].cantidad']").value("Debe ser como mínimo 1."));

        assertThat(ventas.count()).isZero();
    }

    @Test
    void unaVarianteRepetidaSeRechaza() throws Exception {
        registrar(venta(item(negroM, 1), item(negroM, 2)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.sinVariantesRepetidas")
                        .value("Cada prenda, talle y color puede aparecer una sola vez en la venta."));

        assertThat(stock(negroM)).isEqualTo(5);
    }

    @Test
    void unCanalInexistenteSeRechaza() throws Exception {
        registrar("""
                {"compradorNombre": "Ana", "compradorTelefono": "1123456789", "canal": "TELEGRAM",
                 "items": [{"varianteId": %d, "cantidad": 1}]}""".formatted(negroM.getId()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unaVarianteInexistenteDa404() throws Exception {
        registrar(venta("{\"varianteId\": 999999, \"cantidad\": 1}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("La variante no existe."));
    }

    @Test
    void unaVentaInexistenteDa404() throws Exception {
        mvc.perform(comoAdmin(get("/api/admin/ventas/999999")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("La venta no existe."));
    }

    private ResultActions registrar(String cuerpo) throws Exception {
        return mvc.perform(comoAdmin(post("/api/admin/ventas"))
                .contentType(MediaType.APPLICATION_JSON).content(cuerpo));
    }

    private static String venta(String... items) {
        return """
                {"compradorNombre": " Ana Pérez ", "compradorTelefono": "11 2345-6789", "canal": "WHATSAPP",
                 "items": [%s]}""".formatted(String.join(", ", items));
    }

    private static String item(Variante variante, int cantidad) {
        return "{\"varianteId\": %d, \"cantidad\": %d}".formatted(variante.getId(), cantidad);
    }

    private int stock(Variante variante) {
        return variantes.findById(variante.getId()).orElseThrow().getStock();
    }

    private static MockHttpServletRequestBuilder comoAdmin(MockHttpServletRequestBuilder solicitud) {
        return solicitud.with(user("admin@ejemplo.com").roles("ADMIN")).with(csrf());
    }
}
