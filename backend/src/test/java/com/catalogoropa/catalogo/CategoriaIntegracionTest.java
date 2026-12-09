package com.catalogoropa.catalogo;

import static org.hamcrest.Matchers.contains;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.catalogoropa.TestcontainersConfiguration;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * Las pruebas de acceso (login, sesión, CSRF real) están en AccesoIntegracionTest. Acá se simula un
 * administrador autenticado con user() y csrf() para concentrarse en las reglas de las categorías.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class CategoriaIntegracionTest {

    private static final String RUTA = "/api/admin/categorias";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private CategoriaRepository categorias;

    @Autowired
    private ProductoRepository productos;

    @AfterEach
    void limpiar() {
        productos.deleteAll();
        categorias.deleteAll();
    }

    @Test
    void sinSesionNoSePuedeConsultarNiModificar() throws Exception {
        mvc.perform(get(RUTA)).andExpect(status().isUnauthorized());
        mvc.perform(post(RUTA).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(json("Remeras")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void creaCategoriasSinEspaciosSobrantesYLasListaOrdenadasPorNombre() throws Exception {
        crear("  buzos ").andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.nombre").value("buzos"));
        crear("Remeras").andExpect(status().isCreated());
        crear("Camperas").andExpect(status().isCreated());

        mvc.perform(comoAdmin(get(RUTA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].nombre").value(contains("buzos", "Camperas", "Remeras")));
    }

    @Test
    void noPermiteDosCategoriasConElMismoNombreSinDistinguirMayusculas() throws Exception {
        crear("Remeras").andExpect(status().isCreated());

        crear("REMERAS")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Ya existe una categoría llamada «REMERAS»."));
    }

    @Test
    void renombrarPermiteCambiarSoloMayusculasPeroNoUsarElNombreDeOtra() throws Exception {
        long remeras = idDe(crear("remeras"));
        crear("Buzos");

        renombrar(remeras, "Remeras")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Remeras"));
        renombrar(remeras, "buzos").andExpect(status().isConflict());
    }

    @Test
    void unaCategoriaInexistenteDa404() throws Exception {
        renombrar(999_999, "Otra")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("La categoría no existe."));
        mvc.perform(comoAdmin(delete(RUTA + "/999999"))).andExpect(status().isNotFound());
    }

    @Test
    void validaElNombre() throws Exception {
        crear("   ")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.nombre").value("Completá este dato."));
        crear("x".repeat(51))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.nombre").value("Debe tener como máximo 50 caracteres."));
    }

    @Test
    void unIdQueNoEsNumeroDa400() throws Exception {
        mvc.perform(comoAdmin(delete(RUTA + "/abc")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("La solicitud no tiene un formato válido."));
    }

    @Test
    void eliminaUnaCategoria() throws Exception {
        long id = idDe(crear("Remeras"));

        mvc.perform(comoAdmin(delete(RUTA + "/" + id))).andExpect(status().isNoContent());

        mvc.perform(comoAdmin(get(RUTA))).andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void noSeEliminaUnaCategoriaQueTienePrendas() throws Exception {
        long id = idDe(crear("Remeras"));
        productos.save(new Producto("Remera básica", null, categorias.findById(id).orElseThrow(), null));

        mvc.perform(comoAdmin(delete(RUTA + "/" + id)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(
                        "No se puede eliminar «Remeras» porque tiene prendas. Cambiá la categoría de esas prendas primero."));
        mvc.perform(comoAdmin(get(RUTA))).andExpect(jsonPath("$[0].nombre").value("Remeras"));
    }

    private ResultActions crear(String nombre) throws Exception {
        return mvc.perform(comoAdmin(post(RUTA)).contentType(MediaType.APPLICATION_JSON).content(json(nombre)));
    }

    private ResultActions renombrar(long id, String nombre) throws Exception {
        return mvc.perform(comoAdmin(put(RUTA + "/" + id)).contentType(MediaType.APPLICATION_JSON).content(json(nombre)));
    }

    private static MockHttpServletRequestBuilder comoAdmin(MockHttpServletRequestBuilder solicitud) {
        return solicitud.with(user("admin@ejemplo.com").roles("ADMIN")).with(csrf());
    }

    private static long idDe(ResultActions resultado) throws Exception {
        return ((Number) JsonPath.read(resultado.andReturn().getResponse().getContentAsString(), "$.id")).longValue();
    }

    private static String json(String nombre) {
        return "{\"nombre\": \"%s\"}".formatted(nombre);
    }
}
