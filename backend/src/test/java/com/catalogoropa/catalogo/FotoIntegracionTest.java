package com.catalogoropa.catalogo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.catalogoropa.TestcontainersConfiguration;
import com.jayway.jsonpath.JsonPath;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class FotoIntegracionTest {

    // Una carpeta temporal en lugar de la de desarrollo, para poder revisar qué archivos quedan.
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
    private VarianteRepository variantes;

    @Autowired
    private FotoRepository fotos;

    private Producto remera;

    @BeforeEach
    void crearPrenda() {
        remera = productos.save(new Producto("Remera", null, null, null));
    }

    @AfterEach
    void limpiar() throws IOException {
        fotos.deleteAll();
        variantes.deleteAll();
        productos.deleteAll();
        for (Path archivo : archivosGuardados().toList()) {
            Files.delete(archivo);
        }
    }

    @Test
    void sinSesionNoSePuedenCargarNiEliminarFotos() throws Exception {
        mvc.perform(multipart(rutaFotos()).file(archivo("foto.jpg", TipoImagenTest.JPEG)).param("color", "Negro")
                        .with(csrf()))
                .andExpect(status().isUnauthorized());
        mvc.perform(delete("/api/admin/fotos/1").with(csrf())).andExpect(status().isUnauthorized());

        assertThat(archivosGuardados()).isEmpty();
    }

    @Test
    void cargaUnaFotoConUnNombreDeArchivoGeneradoYLaPublicaSinSesion() throws Exception {
        String respuesta = cargar("Negro", archivo("../mi foto.png", TipoImagenTest.PNG))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.color").value("Negro"))
                // Nunca se usa el nombre enviado: UUID más la extensión del tipo detectado.
                .andExpect(jsonPath("$.url").value(matchesPattern("/imagenes/[0-9a-f-]{36}\\.png")))
                .andReturn().getResponse().getContentAsString();

        String url = JsonPath.read(respuesta, "$.url");
        assertThat(archivosGuardados()).hasSize(1);
        assertThat(fotos.findAll()).singleElement()
                .satisfies(f -> assertThat(f.getTipoContenido()).isEqualTo("image/png"));

        mvc.perform(get(url))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_PNG))
                .andExpect(content().bytes(TipoImagenTest.PNG));
    }

    @Test
    void elTipoSeDetectaPorElContenidoYNoPorLaExtension() throws Exception {
        // Un WebP con extensión .jpg se guarda como WebP.
        cargar("Negro", archivo("foto.jpg", TipoImagenTest.WEBP))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.url").value(matchesPattern(".*\\.webp")));

        // Un texto con extensión y tipo de JPEG se rechaza.
        MockMultipartFile falso = new MockMultipartFile("archivo", "foto.jpg", "image/jpeg",
                "no soy una imagen".getBytes(StandardCharsets.UTF_8));
        cargar("Negro", falso)
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.detail").value("La foto debe ser una imagen JPEG, PNG o WebP."));

        assertThat(fotos.count()).isEqualTo(1);
        assertThat(archivosGuardados()).hasSize(1);
    }

    @Test
    void validaElColorYQueHayaUnArchivo() throws Exception {
        cargar("", archivo("foto.jpg", TipoImagenTest.JPEG))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.color").value("Completá este dato."));
        cargar("x".repeat(31), archivo("foto.jpg", TipoImagenTest.JPEG))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.color").value("Debe tener como máximo 30 caracteres."));
        mvc.perform(comoAdmin(multipart(rutaFotos()).param("color", "Negro")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.archivo").value("Completá este dato."));

        assertThat(archivosGuardados()).isEmpty();
    }

    @Test
    void unaPrendaInexistenteDa404YNoGuardaElArchivo() throws Exception {
        mvc.perform(comoAdmin(multipart("/api/admin/productos/999999/fotos")
                        .file(archivo("foto.jpg", TipoImagenTest.JPEG)).param("color", "Negro")))
                .andExpect(status().isNotFound());

        assertThat(archivosGuardados()).isEmpty();
    }

    @Test
    void usaLaFormaExistenteDelColorYElDetalleMuestraLasFotosPorColor() throws Exception {
        variantes.save(new Variante(remera, Talle.M, "Negro"));

        cargar("negro ", archivo("a.jpg", TipoImagenTest.JPEG)).andExpect(jsonPath("$.color").value("Negro"));
        cargar("Blanco", archivo("b.jpg", TipoImagenTest.JPEG));
        cargar("NEGRO", archivo("c.jpg", TipoImagenTest.JPEG));

        mvc.perform(comoAdmin(get("/api/admin/productos/" + remera.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fotos[*].color").value(contains("Blanco", "Negro", "Negro")));
    }

    @Test
    void unaVarianteNuevaUsaLaFormaDelColorDeLasFotos() throws Exception {
        cargar("Verde Agua", archivo("a.jpg", TipoImagenTest.JPEG));

        mvc.perform(comoAdmin(post("/api/admin/productos/" + remera.getId() + "/variantes"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"talle\": \"M\", \"color\": \"verde agua\", \"stockInicial\": 0}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.color").value("Verde Agua"));
    }

    @Test
    void eliminaLaReferenciaYElArchivo() throws Exception {
        long id = idDe(cargar("Negro", archivo("foto.jpg", TipoImagenTest.JPEG)));

        mvc.perform(comoAdmin(delete("/api/admin/fotos/" + id))).andExpect(status().isNoContent());

        assertThat(fotos.count()).isZero();
        assertThat(archivosGuardados()).isEmpty();
        mvc.perform(comoAdmin(delete("/api/admin/fotos/" + id)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("La foto no existe."));
    }

    @Test
    void renombrarUnColorAlcanzaASusFotosAunqueNoTengaVariantes() throws Exception {
        cargar("Negor", archivo("a.jpg", TipoImagenTest.JPEG));
        cargar("Blanco", archivo("b.jpg", TipoImagenTest.JPEG));

        mvc.perform(comoAdmin(post("/api/admin/productos/" + remera.getId() + "/colores/renombrar"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"actual\": \"negor\", \"nuevo\": \"Negro\"}"))
                .andExpect(status().isNoContent());

        assertThat(fotos.findAll()).extracting(Foto::getColor).containsExactlyInAnyOrder("Negro", "Blanco");
    }

    @Test
    void noSePuedeSalirDeLaCarpetaDeImagenes() throws Exception {
        Files.writeString(directorio.getParent().resolve("secreto.txt"), "no publicar");
        try {
            mvc.perform(get("/imagenes/../secreto.txt")).andExpect(status().is4xxClientError());
            mvc.perform(get("/imagenes/%2e%2e/secreto.txt")).andExpect(status().is4xxClientError());
        } finally {
            Files.delete(directorio.getParent().resolve("secreto.txt"));
        }
    }

    private ResultActions cargar(String color, MockMultipartFile archivo) throws Exception {
        return mvc.perform(comoAdmin(multipart(rutaFotos()).file(archivo).param("color", color)));
    }

    private String rutaFotos() {
        return "/api/admin/productos/" + remera.getId() + "/fotos";
    }

    private static MockMultipartFile archivo(String nombre, byte[] contenido) {
        return new MockMultipartFile("archivo", nombre, "application/octet-stream", contenido);
    }

    private static Stream<Path> archivosGuardados() throws IOException {
        try (Stream<Path> archivos = Files.list(directorio)) {
            return archivos.toList().stream();
        }
    }

    private static MockHttpServletRequestBuilder comoAdmin(MockHttpServletRequestBuilder solicitud) {
        return solicitud.with(user("admin@ejemplo.com").roles("ADMIN")).with(csrf());
    }

    private static long idDe(ResultActions resultado) throws Exception {
        return ((Number) JsonPath.read(resultado.andReturn().getResponse().getContentAsString(), "$.id")).longValue();
    }
}
