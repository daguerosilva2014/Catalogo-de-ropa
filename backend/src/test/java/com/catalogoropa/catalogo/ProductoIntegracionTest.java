package com.catalogoropa.catalogo;

import static org.hamcrest.Matchers.contains;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.catalogoropa.TestcontainersConfiguration;
import com.jayway.jsonpath.JsonPath;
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
class ProductoIntegracionTest {

    private static final String RUTA = "/api/admin/productos";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ProductoRepository productos;

    @Autowired
    private CategoriaRepository categorias;

    private Categoria remeras;

    @BeforeEach
    void crearCategoria() {
        remeras = categorias.save(new Categoria("Remeras"));
    }

    @AfterEach
    void limpiar() {
        productos.deleteAll();
        categorias.deleteAll();
    }

    @Test
    void sinSesionNoSePuedeConsultar() throws Exception {
        mvc.perform(get(RUTA)).andExpect(status().isUnauthorized());
    }

    @Test
    void unaPrendaNuevaEmpiezaComoBorradorConTodosSusDatos() throws Exception {
        crear("""
                {"nombre": " Remera básica ", "descripcion": "Algodón peinado", "categoriaId": %d, "precio": 19999.90}
                """.formatted(remeras.getId()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.nombre").value("Remera básica"))
                .andExpect(jsonPath("$.descripcion").value("Algodón peinado"))
                .andExpect(jsonPath("$.categoria.nombre").value("Remeras"))
                .andExpect(jsonPath("$.precio").value(19999.90))
                .andExpect(jsonPath("$.estado").value("BORRADOR"));
    }

    @Test
    void unBorradorPuedeTenerSoloElNombre() throws Exception {
        crear("""
                {"nombre": "Buzo", "descripcion": "   "}""")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.descripcion").doesNotExist())
                .andExpect(jsonPath("$.categoria").doesNotExist())
                .andExpect(jsonPath("$.precio").doesNotExist());
    }

    @Test
    void validaNombrePrecioYDescripcion() throws Exception {
        crear("""
                {"nombre": "", "precio": 0, "descripcion": "%s"}""".formatted("x".repeat(2001)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.nombre").value("Completá este dato."))
                .andExpect(jsonPath("$.campos.precio").value("Debe ser mayor que cero."))
                .andExpect(jsonPath("$.campos.descripcion").value("Debe tener como máximo 2000 caracteres."));
        crear("""
                {"nombre": "Buzo", "precio": 10.555}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.precio").value("Admite hasta 10 cifras enteras y 2 decimales."));
    }

    @Test
    void unaCategoriaInexistenteSeRechaza() throws Exception {
        crear("""
                {"nombre": "Buzo", "categoriaId": 999999}""")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("La categoría elegida ya no existe."));
    }

    @Test
    void modificaUnaPrendaYSeConsultaSuDetalle() throws Exception {
        long id = idDe(crear("""
                {"nombre": "Remera", "categoriaId": %d, "precio": 100}""".formatted(remeras.getId())));
        Categoria buzos = categorias.save(new Categoria("Buzos"));

        mvc.perform(comoAdmin(put(RUTA + "/" + id)).contentType(MediaType.APPLICATION_JSON).content("""
                        {"nombre": "Buzo canguro", "descripcion": "Con capucha", "categoriaId": %d, "precio": 35000}
                        """.formatted(buzos.getId())))
                .andExpect(status().isOk());

        mvc.perform(comoAdmin(get(RUTA + "/" + id)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Buzo canguro"))
                .andExpect(jsonPath("$.descripcion").value("Con capucha"))
                .andExpect(jsonPath("$.categoria.nombre").value("Buzos"))
                .andExpect(jsonPath("$.precio").value(35000));
    }

    @Test
    void sePuedeQuitarLaCategoriaYElPrecioDeUnBorrador() throws Exception {
        long id = idDe(crear("""
                {"nombre": "Remera", "categoriaId": %d, "precio": 100}""".formatted(remeras.getId())));

        mvc.perform(comoAdmin(put(RUTA + "/" + id)).contentType(MediaType.APPLICATION_JSON).content("""
                        {"nombre": "Remera"}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.categoria").doesNotExist())
                .andExpect(jsonPath("$.precio").doesNotExist());
    }

    @Test
    void listaLasPrendasConLaUltimaModificadaPrimero() throws Exception {
        crear("""
                {"nombre": "Primera"}""");
        crear("""
                {"nombre": "Segunda", "categoriaId": %d}""".formatted(remeras.getId()));

        mvc.perform(comoAdmin(get(RUTA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].nombre").value(contains("Segunda", "Primera")))
                .andExpect(jsonPath("$[0].categoria.nombre").value("Remeras"));
    }

    @Test
    void unaPrendaInexistenteDa404() throws Exception {
        mvc.perform(comoAdmin(get(RUTA + "/999999")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("La prenda no existe."));
    }

    private ResultActions crear(String json) throws Exception {
        return mvc.perform(comoAdmin(post(RUTA)).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private static MockHttpServletRequestBuilder comoAdmin(MockHttpServletRequestBuilder solicitud) {
        return solicitud.with(user("admin@ejemplo.com").roles("ADMIN")).with(csrf());
    }

    private static long idDe(ResultActions resultado) throws Exception {
        return ((Number) JsonPath.read(resultado.andReturn().getResponse().getContentAsString(), "$.id")).longValue();
    }
}
