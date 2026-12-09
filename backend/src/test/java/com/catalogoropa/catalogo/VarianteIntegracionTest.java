package com.catalogoropa.catalogo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.catalogoropa.TestcontainersConfiguration;
import com.catalogoropa.inventario.MovimientoStock;
import com.catalogoropa.inventario.MovimientoStockRepository;
import com.catalogoropa.inventario.TipoMovimiento;
import com.jayway.jsonpath.JsonPath;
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
class VarianteIntegracionTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ProductoRepository productos;

    @Autowired
    private VarianteRepository variantes;

    @Autowired
    private MovimientoStockRepository movimientos;

    private Producto remera;

    @BeforeEach
    void crearPrenda() {
        remera = productos.save(new Producto("Remera", null, null, null));
    }

    @AfterEach
    void limpiar() {
        movimientos.deleteAll();
        variantes.deleteAll();
        productos.deleteAll();
    }

    @Test
    void sinSesionNoSePuedenCrearVariantes() throws Exception {
        mvc.perform(post(rutaVariantes()).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(json("M", "Negro", 1)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void creaUnaVarianteConStockInicialYRegistraLaCargaInicial() throws Exception {
        crearVariante("M", " Negro ", 5)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.talle").value("M"))
                .andExpect(jsonPath("$.color").value("Negro"))
                .andExpect(jsonPath("$.stock").value(5));

        List<MovimientoStock> registrados = movimientos.findAll();
        assertThat(registrados).hasSize(1);
        MovimientoStock carga = registrados.get(0);
        assertThat(carga.getTipo()).isEqualTo(TipoMovimiento.CARGA_INICIAL);
        assertThat(carga.getCambio()).isEqualTo(5);
        assertThat(carga.getStockResultante()).isEqualTo(5);
    }

    @Test
    void unStockInicialDeCeroNoGeneraMovimiento() throws Exception {
        crearVariante("M", "Negro", 0).andExpect(status().isCreated()).andExpect(jsonPath("$.stock").value(0));

        assertThat(movimientos.count()).isZero();
    }

    @Test
    void elMismoColorConOtrasMayusculasUsaLaFormaExistenteYNoPermiteRepetirTalle() throws Exception {
        crearVariante("M", "Negro", 1);

        crearVariante("L", "negro", 1).andExpect(status().isCreated()).andExpect(jsonPath("$.color").value("Negro"));
        crearVariante("M", "NEGRO", 1)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("La prenda ya tiene la variante Negro talle M."));
    }

    @Test
    void elDetalleDeLaPrendaMuestraLasVariantesPorColorYTalle() throws Exception {
        crearVariante("XL", "Negro", 1);
        crearVariante("S", "Negro", 2);
        crearVariante("M", "Blanco", 3);

        mvc.perform(comoAdmin(get("/api/admin/productos/" + remera.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.variantes[*].color").value(contains("Blanco", "Negro", "Negro")))
                .andExpect(jsonPath("$.variantes[*].talle").value(contains("M", "S", "XL")))
                .andExpect(jsonPath("$.variantes[*].stock").value(contains(3, 2, 1)));
    }

    @Test
    void validaLosDatos() throws Exception {
        crearVariante("M", "", -1)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.color").value("Completá este dato."))
                .andExpect(jsonPath("$.campos.stockInicial").value("No puede ser negativo."));
        crearVariante("M", "Negro", 100_001)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.stockInicial").value("Debe ser como máximo 100000."));
        crearVariante("XS", "Negro", 1).andExpect(status().isBadRequest());
    }

    @Test
    void unaPrendaInexistenteDa404() throws Exception {
        mvc.perform(comoAdmin(post("/api/admin/productos/999999/variantes"))
                        .contentType(MediaType.APPLICATION_JSON).content(json("M", "Negro", 1)))
                .andExpect(status().isNotFound());
    }

    @Test
    void seEliminaUnaVarianteSinMovimientosPeroNoUnaConMovimientos() throws Exception {
        long sinMovimientos = idDe(crearVariante("M", "Negro", 0));
        long conMovimientos = idDe(crearVariante("L", "Negro", 3));

        mvc.perform(comoAdmin(delete("/api/admin/variantes/" + sinMovimientos))).andExpect(status().isNoContent());
        mvc.perform(comoAdmin(delete("/api/admin/variantes/" + conMovimientos)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("No se puede eliminar la variante Negro talle L porque tiene "
                        + "movimientos de stock. Si no la vas a vender más, ajustá su stock a 0."));

        assertThat(variantes.findAll()).extracting(Variante::getId).containsExactly(conMovimientos);
    }

    @Test
    void renombraUnColorEnTodasSusVariantes() throws Exception {
        crearVariante("M", "Negor", 1);
        crearVariante("L", "Negor", 1);
        crearVariante("M", "Blanco", 1);

        renombrar("negor", "Negro").andExpect(status().isNoContent());

        assertThat(variantes.findAll()).extracting(Variante::getColor)
                .containsExactlyInAnyOrder("Negro", "Negro", "Blanco");
    }

    @Test
    void noRenombraSiQuedariaUnaVarianteRepetidaNiSiElColorNoExiste() throws Exception {
        crearVariante("M", "Negro", 1);
        crearVariante("M", "Azul", 1);
        crearVariante("L", "Azul", 1);

        renombrar("Azul", "negro")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("No se puede renombrar: la prenda ya tiene la variante negro talle M."));
        renombrar("Rojo", "Verde")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("La prenda no tiene el color «Rojo»."));

        assertThat(variantes.findAll()).extracting(Variante::getColor)
                .containsExactlyInAnyOrder("Negro", "Azul", "Azul");
    }

    @Test
    void sePuedeCambiarSoloLasMayusculasDeUnColor() throws Exception {
        crearVariante("M", "negro", 1);

        renombrar("negro", "Negro").andExpect(status().isNoContent());

        assertThat(variantes.findAll()).extracting(Variante::getColor).containsExactly("Negro");
    }

    private ResultActions crearVariante(String talle, String color, int stock) throws Exception {
        return mvc.perform(comoAdmin(post(rutaVariantes())).contentType(MediaType.APPLICATION_JSON)
                .content(json(talle, color, stock)));
    }

    private ResultActions renombrar(String actual, String nuevo) throws Exception {
        return mvc.perform(comoAdmin(post("/api/admin/productos/" + remera.getId() + "/colores/renombrar"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"actual\": \"%s\", \"nuevo\": \"%s\"}".formatted(actual, nuevo)));
    }

    private String rutaVariantes() {
        return "/api/admin/productos/" + remera.getId() + "/variantes";
    }

    private static MockHttpServletRequestBuilder comoAdmin(MockHttpServletRequestBuilder solicitud) {
        return solicitud.with(user("admin@ejemplo.com").roles("ADMIN")).with(csrf());
    }

    private static long idDe(ResultActions resultado) throws Exception {
        return ((Number) JsonPath.read(resultado.andReturn().getResponse().getContentAsString(), "$.id")).longValue();
    }

    private static String json(String talle, String color, int stock) {
        return "{\"talle\": \"%s\", \"color\": \"%s\", \"stockInicial\": %d}".formatted(talle, color, stock);
    }
}
