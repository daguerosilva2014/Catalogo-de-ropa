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
class AnulacionIntegracionTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private Variantes altaDeVariantes;

    @Autowired
    private Ventas registroDeVentas;

    @Autowired
    private Devoluciones registroDeDevoluciones;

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
    void sinSesionNoSePuedeAnular() throws Exception {
        mvc.perform(post(rutaAnulacion()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(anulacion()))
                .andExpect(status().isUnauthorized());

        assertThat(ventas.findById(venta.getId()).orElseThrow().estaAnulada()).isFalse();
    }

    @Test
    void anularReponeLasUnidadesElegidasConSuMovimiento() throws Exception {
        // Del negro vuelven 2 de 3; del blanco, ninguna (por ejemplo, la prenda no volvió).
        anular(anulacion(reposicion(itemNegro, 2), reposicion(itemBlanco, 0)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("ANULADA"))
                .andExpect(jsonPath("$.fechaAnulacion").isString())
                .andExpect(jsonPath("$.items[*].disponiblesParaDevolver").value(contains(0, 0)));

        assertThat(stock(negroM)).isEqualTo(4);
        assertThat(stock(blancoS)).isEqualTo(1);
        assertThat(movimientos.findAll()).filteredOn(m -> m.getTipo() == TipoMovimiento.ANULACION)
                .extracting(MovimientoStock::getVariante)
                .extracting(Variante::getId)
                .containsExactly(negroM.getId());
        assertThat(movimientos.findAll()).filteredOn(m -> m.getTipo() == TipoMovimiento.ANULACION)
                .extracting(MovimientoStock::getMotivo)
                .containsExactly("Anulación de la venta n.º " + venta.getId());
    }

    @Test
    void sinIndicarPrendasSeAnulaSinReponerStock() throws Exception {
        anular(anulacion()).andExpect(status().isOk()).andExpect(jsonPath("$.estado").value("ANULADA"));

        assertThat(stock(negroM)).isEqualTo(2);
        assertThat(movimientos.findAll()).noneMatch(m -> m.getTipo() == TipoMovimiento.ANULACION);
    }

    @Test
    void conDevolucionesPreviasNoSePuedeReponerMasDeLoQueNoSeDevolvio() throws Exception {
        registroDeDevoluciones.registrar(venta.getId(), null,
                List.of(new Devoluciones.ItemDevuelto(itemNegro.getId(), 2)));

        anular(anulacion(reposicion(itemNegro, 2)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("No se anuló la venta: revisá las cantidades."))
                .andExpect(jsonPath("$.errores").value(contains(
                        "Remera Negro talle M: se pueden reponer 1 unidad y se indicaron 2.")));
        assertThat(ventas.findById(venta.getId()).orElseThrow().estaAnulada()).isFalse();
        assertThat(stock(negroM)).isEqualTo(4);

        anular(anulacion(reposicion(itemNegro, 1))).andExpect(status().isOk());
        assertThat(stock(negroM)).isEqualTo(5);
    }

    @Test
    void unaVentaAnuladaNoAdmiteOtraAnulacionNiDevoluciones() throws Exception {
        anular(anulacion()).andExpect(status().isOk());

        anular(anulacion(reposicion(itemNegro, 1)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("La venta ya está anulada."));
        mvc.perform(comoAdmin(post("/api/admin/ventas/" + venta.getId() + "/devoluciones"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\": [{\"itemVentaId\": %d, \"cantidad\": 1}]}".formatted(itemNegro.getId())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("La venta está anulada: no admite devoluciones."));

        assertThat(stock(negroM)).isEqualTo(2);
    }

    @Test
    void laVentaAnuladaSigueVisibleEnLaListaYEnSuDetalle() throws Exception {
        anular(anulacion()).andExpect(status().isOk());

        mvc.perform(comoAdmin(get("/api/admin/ventas")))
                .andExpect(jsonPath("$.ventas[0].estado").value("ANULADA"))
                .andExpect(jsonPath("$.ventas[0].total").value(80000.00));
        mvc.perform(comoAdmin(get("/api/admin/ventas/" + venta.getId())))
                .andExpect(jsonPath("$.estado").value("ANULADA"))
                .andExpect(jsonPath("$.items.length()").value(2));
    }

    @Test
    void validaLasCantidadesAReponer() throws Exception {
        anular(anulacion(reposicion(itemNegro, -1)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos['items[0].cantidadAReponer']").value("No puede ser negativo."));
        anular(anulacion(reposicion(itemNegro, 1), reposicion(itemNegro, 1)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.sinItemsRepetidos")
                        .value("Cada prenda puede aparecer una sola vez en la anulación."));

        assertThat(ventas.findById(venta.getId()).orElseThrow().estaAnulada()).isFalse();
    }

    @Test
    void unaVentaInexistenteDa404() throws Exception {
        mvc.perform(comoAdmin(post("/api/admin/ventas/999999/anulacion"))
                        .contentType(MediaType.APPLICATION_JSON).content(anulacion()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("La venta no existe."));
    }

    private ResultActions anular(String cuerpo) throws Exception {
        return mvc.perform(comoAdmin(post(rutaAnulacion())).contentType(MediaType.APPLICATION_JSON).content(cuerpo));
    }

    private String rutaAnulacion() {
        return "/api/admin/ventas/" + venta.getId() + "/anulacion";
    }

    private static String anulacion(String... reposiciones) {
        return "{\"items\": [%s]}".formatted(String.join(", ", reposiciones));
    }

    private static String reposicion(ItemVenta item, int cantidad) {
        return "{\"itemVentaId\": %d, \"cantidadAReponer\": %d}".formatted(item.getId(), cantidad);
    }

    private int stock(Variante variante) {
        return variantes.findById(variante.getId()).orElseThrow().getStock();
    }

    private static MockHttpServletRequestBuilder comoAdmin(MockHttpServletRequestBuilder solicitud) {
        return solicitud.with(user("admin@ejemplo.com").roles("ADMIN")).with(csrf());
    }
}
