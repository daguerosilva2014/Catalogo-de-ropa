package com.catalogoropa.inventario;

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
class InventarioIntegracionTest {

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

    private Producto remera;
    private Variante negroM;

    @BeforeEach
    void crearVariante() {
        remera = productos.save(new Producto("Remera", null, null, null));
        negroM = altaDeVariantes.crear(remera.getId(), Talle.M, "Negro", 5);
    }

    @AfterEach
    void limpiar() {
        movimientos.deleteAll();
        variantes.deleteAll();
        productos.deleteAll();
    }

    @Test
    void sinSesionNoSePuedeModificarElStock() throws Exception {
        mvc.perform(post("/api/admin/variantes/" + negroM.getId() + "/ingresos").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"cantidad\": 1}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void unIngresoSumaUnidadesYQuedaEnElHistorial() throws Exception {
        ingreso(3)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tipo").value("INGRESO"))
                .andExpect(jsonPath("$.cambio").value(3))
                .andExpect(jsonPath("$.stockResultante").value(8))
                .andExpect(jsonPath("$.motivo").doesNotExist());

        assertThat(stockActual()).isEqualTo(8);
    }

    @Test
    void unAjusteCorrigeElStockConSuMotivo() throws Exception {
        ajuste(2, " Conteo físico ")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tipo").value("AJUSTE"))
                .andExpect(jsonPath("$.cambio").value(-3))
                .andExpect(jsonPath("$.stockResultante").value(2))
                .andExpect(jsonPath("$.motivo").value("Conteo físico"));

        assertThat(stockActual()).isEqualTo(2);
    }

    @Test
    void unAjusteAlMismoStockSeRechazaSinRegistrarMovimiento() throws Exception {
        ajuste(5, "Conteo")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("El stock ya es 5: el ajuste no cambiaría nada."));

        assertThat(movimientos.count()).isEqualTo(1);
    }

    @Test
    void validaCantidadesYMotivo() throws Exception {
        ingreso(0)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.cantidad").value("Debe ser como mínimo 1."));
        ajuste(-1, " ")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.cantidadFinal").value("No puede ser negativo."))
                .andExpect(jsonPath("$.campos.motivo").value("Completá este dato."));

        assertThat(stockActual()).isEqualTo(5);
    }

    @Test
    void unaVarianteInexistenteDa404() throws Exception {
        mvc.perform(comoAdmin(post("/api/admin/variantes/999999/ingresos"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"cantidad\": 1}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("La variante no existe."));
    }

    @Test
    void elHistorialMuestraLosMovimientosDeLaPrendaDelMasRecienteAlMasAntiguo() throws Exception {
        Variante blancoS = altaDeVariantes.crear(remera.getId(), Talle.S, "Blanco", 0);
        ingreso(3);
        mvc.perform(comoAdmin(post("/api/admin/variantes/" + blancoS.getId() + "/ingresos"))
                .contentType(MediaType.APPLICATION_JSON).content("{\"cantidad\": 2}"));
        ajuste(1, "Rotura");

        mvc.perform(comoAdmin(get("/api/admin/productos/" + remera.getId() + "/movimientos")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pagina").value(0))
                .andExpect(jsonPath("$.totalPaginas").value(1))
                .andExpect(jsonPath("$.movimientos[*].tipo").value(contains("AJUSTE", "INGRESO", "INGRESO", "CARGA_INICIAL")))
                .andExpect(jsonPath("$.movimientos[*].color").value(contains("Negro", "Blanco", "Negro", "Negro")))
                .andExpect(jsonPath("$.movimientos[*].stockResultante").value(contains(1, 2, 8, 5)))
                .andExpect(jsonPath("$.movimientos[0].motivo").value("Rotura"))
                .andExpect(jsonPath("$.movimientos[0].fecha").isString());
    }

    @Test
    void elHistorialSePagina() throws Exception {
        for (int i = 0; i < OperacionesDeStock.MOVIMIENTOS_POR_PAGINA; i++) {
            ingreso(1);
        }

        mvc.perform(comoAdmin(get("/api/admin/productos/" + remera.getId() + "/movimientos?pagina=1")))
                .andExpect(jsonPath("$.totalPaginas").value(2))
                .andExpect(jsonPath("$.movimientos.length()").value(1))
                .andExpect(jsonPath("$.movimientos[0].tipo").value("CARGA_INICIAL"));
    }

    @Test
    void elHistorialDeUnaPrendaInexistenteDa404() throws Exception {
        mvc.perform(comoAdmin(get("/api/admin/productos/999999/movimientos"))).andExpect(status().isNotFound());
    }

    private ResultActions ingreso(int cantidad) throws Exception {
        return mvc.perform(comoAdmin(post("/api/admin/variantes/" + negroM.getId() + "/ingresos"))
                .contentType(MediaType.APPLICATION_JSON).content("{\"cantidad\": %d}".formatted(cantidad)));
    }

    private ResultActions ajuste(int cantidadFinal, String motivo) throws Exception {
        return mvc.perform(comoAdmin(post("/api/admin/variantes/" + negroM.getId() + "/ajustes"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"cantidadFinal\": %d, \"motivo\": \"%s\"}".formatted(cantidadFinal, motivo)));
    }

    private int stockActual() {
        return variantes.findById(negroM.getId()).orElseThrow().getStock();
    }

    private static MockHttpServletRequestBuilder comoAdmin(MockHttpServletRequestBuilder solicitud) {
        return solicitud.with(user("admin@ejemplo.com").roles("ADMIN")).with(csrf());
    }
}
