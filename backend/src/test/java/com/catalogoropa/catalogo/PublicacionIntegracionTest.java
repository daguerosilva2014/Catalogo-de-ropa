package com.catalogoropa.catalogo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.empty;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.catalogoropa.TestcontainersConfiguration;
import com.catalogoropa.inventario.MovimientoStockRepository;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class PublicacionIntegracionTest {

    @TempDir
    static Path directorio;

    @DynamicPropertySource
    static void carpetaDeImagenes(DynamicPropertyRegistry propiedades) {
        propiedades.add("app.imagenes.directorio", () -> directorio.toString());
    }

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ProductoRepository productos;

    @Autowired
    private CategoriaRepository categorias;

    @Autowired
    private VarianteRepository variantes;

    @Autowired
    private FotoRepository fotos;

    @Autowired
    private MovimientoStockRepository movimientos;

    private Categoria remeras;
    private Producto remera;

    /** Una prenda completa en borrador: datos generales, una variante negra y una foto negra. */
    @BeforeEach
    void crearPrendaCompleta() throws IOException {
        remeras = categorias.save(new Categoria("Remeras"));
        remera = productos.save(new Producto("Remera", "Algodón", remeras, new BigDecimal("1000.00")));
        variantes.save(new Variante(remera, Talle.M, "Negro"));
        guardarFoto("Negro", "negra.jpg");
    }

    @AfterEach
    void limpiar() throws IOException {
        movimientos.deleteAll();
        fotos.deleteAll();
        variantes.deleteAll();
        productos.deleteAll();
        categorias.deleteAll();
        try (var archivos = Files.list(directorio)) {
            for (Path archivo : archivos.toList()) {
                Files.delete(archivo);
            }
        }
    }

    @Test
    void sinSesionNoSePuedePublicarNiDespublicar() throws Exception {
        mvc.perform(post(ruta("/publicar")).with(csrf())).andExpect(status().isUnauthorized());
        mvc.perform(post(ruta("/despublicar")).with(csrf())).andExpect(status().isUnauthorized());
    }

    @Test
    void publicaUnaPrendaCompletaYPublicarlaDeNuevoNoCambiaNada() throws Exception {
        enviar(post(ruta("/publicar")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("PUBLICADO"))
                .andExpect(jsonPath("$.requisitosFaltantes").value(empty()));
        enviar(post(ruta("/publicar"))).andExpect(status().isOk()).andExpect(jsonPath("$.estado").value("PUBLICADO"));
    }

    @Test
    void noPublicaUnaPrendaIncompletaEInformaLoQueFalta() throws Exception {
        Producto incompleta = productos.save(new Producto("Buzo", null, null, null));
        variantes.save(new Variante(incompleta, Talle.L, "Gris"));

        enviar(post("/api/admin/productos/" + incompleta.getId() + "/publicar"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail").value("Para publicar la prenda falta completar algunos datos."))
                .andExpect(jsonPath("$.errores").value(contains("Falta la descripción.", "Falta la categoría.",
                        "Falta el precio.", "Falta una foto del color Gris.")));

        assertThat(productos.findById(incompleta.getId()).orElseThrow().getEstado())
                .isEqualTo(EstadoPublicacion.BORRADOR);
        // El detalle muestra lo mismo, para avisarlo antes de intentar publicar.
        enviar(get("/api/admin/productos/" + incompleta.getId()))
                .andExpect(jsonPath("$.requisitosFaltantes").value(contains("Falta la descripción.",
                        "Falta la categoría.", "Falta el precio.", "Falta una foto del color Gris.")));
    }

    @Test
    void despublicaYSePuedeVolverAPublicar() throws Exception {
        enviar(post(ruta("/publicar")));

        enviar(post(ruta("/despublicar"))).andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("DESPUBLICADO"));
        enviar(post(ruta("/publicar"))).andExpect(status().isOk()).andExpect(jsonPath("$.estado").value("PUBLICADO"));
    }

    @Test
    void despublicarUnBorradorLoDejaComoBorrador() throws Exception {
        enviar(post(ruta("/despublicar"))).andExpect(status().isOk()).andExpect(jsonPath("$.estado").value("BORRADOR"));
    }

    @Test
    void unaPrendaInexistenteDa404() throws Exception {
        enviar(post("/api/admin/productos/999999/publicar")).andExpect(status().isNotFound());
    }

    @Test
    void unaPrendaPublicadaNoPuedePerderSusDatosGeneralesPeroSiCambiarlos() throws Exception {
        publicarDirecto();

        modificar("{\"nombre\": \"Remera\", \"descripcion\": \"Algodón\", \"categoriaId\": " + remeras.getId() + "}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("No se puede hacer este cambio porque la prenda está publicada "
                        + "y quedaría incompleta. Falta el precio. Si necesitás hacerlo, despublicala primero."));
        assertThat(productos.findById(remera.getId()).orElseThrow().getPrecio()).isEqualByComparingTo("1000");

        modificar("{\"nombre\": \"Remera lisa\", \"descripcion\": \"Algodón\", \"categoriaId\": " + remeras.getId()
                + ", \"precio\": 1200}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Remera lisa"))
                .andExpect(jsonPath("$.categoria.nombre").value("Remeras"));
    }

    @Test
    void unaPrendaPublicadaNoPuedeQuedarseSinVariantes() throws Exception {
        publicarDirecto();
        Variante unica = variantes.findByProducto(remera).get(0);

        enviar(delete("/api/admin/variantes/" + unica.getId()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(containsString("Falta al menos una variante.")));

        assertThat(variantes.findById(unica.getId())).isPresent();
    }

    @Test
    void aUnaPrendaPublicadaSoloSeLeAgreganVariantesDeColoresConFotos() throws Exception {
        publicarDirecto();

        crearVariante("L", "Rojo", 3)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(containsString("Falta una foto del color Rojo.")));
        assertThat(variantes.findByProducto(remera)).hasSize(1);
        assertThat(movimientos.count()).isZero();

        crearVariante("L", "negro", 3).andExpect(status().isCreated());
        guardarFoto("Rojo", "roja.jpg");
        crearVariante("L", "Rojo", 3).andExpect(status().isCreated());
    }

    @Test
    void enUnaPrendaPublicadaNoSeEliminaLaUltimaFotoDeUnColorConVariantes() throws Exception {
        publicarDirecto();
        Foto unica = fotos.findByProducto(remera).get(0);

        enviar(delete("/api/admin/fotos/" + unica.getId()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(containsString("Falta una foto del color Negro.")));
        // Se deshizo todo: la referencia y el archivo siguen.
        assertThat(fotos.findById(unica.getId())).isPresent();
        assertThat(directorio.resolve(unica.getClave())).exists();

        // Con otra foto del mismo color, sí se puede eliminar; también la de un color sin variantes.
        guardarFoto("Negro", "negra-2.jpg");
        Foto deColorSinVariantes = guardarFoto("Blanco", "blanca.jpg");
        enviar(delete("/api/admin/fotos/" + unica.getId())).andExpect(status().isNoContent());
        enviar(delete("/api/admin/fotos/" + deColorSinVariantes.getId())).andExpect(status().isNoContent());
        assertThat(directorio.resolve(unica.getClave())).doesNotExist();
    }

    @Test
    void enUnBorradorSePuedeQuitarTodo() throws Exception {
        enviar(delete("/api/admin/fotos/" + fotos.findByProducto(remera).get(0).getId()))
                .andExpect(status().isNoContent());
        enviar(delete("/api/admin/variantes/" + variantes.findByProducto(remera).get(0).getId()))
                .andExpect(status().isNoContent());
        modificar("{\"nombre\": \"Remera\"}").andExpect(status().isOk());
    }

    private void publicarDirecto() {
        remera.publicar();
        remera = productos.save(remera);
    }

    private Foto guardarFoto(String color, String clave) throws IOException {
        Files.write(directorio.resolve(clave), TipoImagenTest.JPEG);
        return fotos.save(new Foto(remera, color, clave, "image/jpeg"));
    }

    private ResultActions modificar(String cuerpo) throws Exception {
        return enviar(put(ruta("")).contentType(MediaType.APPLICATION_JSON).content(cuerpo));
    }

    private ResultActions crearVariante(String talle, String color, int stock) throws Exception {
        return enviar(post(ruta("/variantes")).contentType(MediaType.APPLICATION_JSON)
                .content("{\"talle\": \"%s\", \"color\": \"%s\", \"stockInicial\": %d}".formatted(talle, color, stock)));
    }

    private ResultActions enviar(MockHttpServletRequestBuilder solicitud) throws Exception {
        return mvc.perform(solicitud.with(user("admin@ejemplo.com").roles("ADMIN")).with(csrf()));
    }

    private String ruta(String resto) {
        return "/api/admin/productos/" + remera.getId() + resto;
    }
}
