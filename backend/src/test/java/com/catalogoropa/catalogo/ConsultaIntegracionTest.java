package com.catalogoropa.catalogo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.catalogoropa.TestcontainersConfiguration;
import com.catalogoropa.comun.Telefono;
import com.catalogoropa.mensajes.PlantillasDeMensaje;
import com.catalogoropa.mensajes.TipoMensaje;
import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import java.math.BigDecimal;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@TestPropertySource(properties = "app.whatsapp.numero=5491100001111")
class ConsultaIntegracionTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ConsultasWhatsapp consultas;

    @Autowired
    private ProductoRepository productos;

    @Autowired
    private CategoriaRepository categorias;

    @Autowired
    private VarianteRepository variantes;

    @Autowired
    private PlantillasDeMensaje plantillas;

    private Categoria remeras;

    @BeforeEach
    void preparar() {
        consultas.reiniciarLimite();
        remeras = categorias.save(new Categoria("Remeras"));
    }

    @AfterEach
    void limpiar() {
        plantillas.restaurar(TipoMensaje.CONSULTA_COMPRA);
        variantes.deleteAll();
        productos.deleteAll();
        categorias.deleteAll();
    }

    @Test
    void conElCarritoVerificadoDevuelveElEnlaceSinTocarElStock() throws Exception {
        Variante negraM = variante(publicada("Remera básica", "20000"), Talle.M, "Negro", 5);

        String respuesta = consultar(solicitud("Ana  Pérez", "011 2345-6789",
                item(negraM, 2, "20000.00")))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        String url = JsonPath.read(respuesta, "$.urlWhatsapp");
        assertThat(url).startsWith("https://wa.me/5491100001111?text=").doesNotContain("+");
        String texto = URLDecoder.decode(url.substring(url.indexOf("text=") + 5), StandardCharsets.UTF_8);
        assertThat(texto).isEqualTo("""
                Hola, soy Ana Pérez (+5491123456789). Quiero consultar por:
                - Remera básica, talle M, color Negro: 2 × $ 20.000,00 = $ 40.000,00
                Total estimado: $ 40.000,00
                Entiendo que la disponibilidad se tiene que confirmar.""");
        // La consulta no reserva ni descuenta stock.
        assertThat(variantes.findById(negraM.getId()).orElseThrow().getStock()).isEqualTo(5);
    }

    @Test
    void usaElTextoQueEligioElAdministrador() throws Exception {
        Variante negraM = variante(publicada("Remera básica", "20000"), Talle.M, "Negro", 5);
        plantillas.guardar(TipoMensaje.CONSULTA_COMPRA, "¡Buenas! Soy {nombre}.\n{productos}\nTotal: {total}");

        String respuesta = consultar(solicitud("Ana", "1123456789", item(negraM, 1, "20000.00")))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        String url = JsonPath.read(respuesta, "$.urlWhatsapp");
        String texto = URLDecoder.decode(url.substring(url.indexOf("text=") + 5), StandardCharsets.UTF_8);
        assertThat(texto).isEqualTo("""
                ¡Buenas! Soy Ana.
                - Remera básica, talle M, color Negro: 1 × $ 20.000,00 = $ 20.000,00
                Total: $ 20.000,00""");
    }

    @Test
    void informaTodosLosProblemasJuntosSinRevelarElStock() throws Exception {
        Producto remera = publicada("Remera", "20000");
        Variante pocasUnidades = variante(remera, Talle.M, "Negro", 1);
        Variante conPrecioViejo = variante(remera, Talle.L, "Negro", 3);
        Producto borrador = productos.save(new Producto("Buzo", null, remeras, new BigDecimal("1000")));
        Variante deBorrador = variante(borrador, Talle.S, "Gris", 3);

        consultar(solicitud("Ana", "1123456789",
                item(pocasUnidades, 2, "20000"),
                item(conPrecioViejo, 1, "18000"),
                item(deBorrador, 1, "1000"),
                """
                {"varianteId": 999999, "cantidad": 1, "precioMostrado": 500}"""))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.problemas[*].tipo")
                        .value(containsInAnyOrder("SIN_STOCK", "PRECIO_CAMBIADO", "NO_DISPONIBLE", "NO_DISPONIBLE")))
                .andExpect(jsonPath("$.problemas[0].varianteId").value(pocasUnidades.getId()))
                .andExpect(jsonPath("$.problemas[0].mensaje").value(not(containsString("1"))))
                .andExpect(jsonPath("$.problemas[0]").value(not(hasKey("stock"))))
                .andExpect(jsonPath("$.problemas[1].varianteId").value(conPrecioViejo.getId()))
                .andExpect(jsonPath("$.problemas[1].precioActual").value(20000.0))
                .andExpect(jsonPath("$.problemas[1].mensaje").value("El precio cambió a $ 20.000,00."))
                .andExpect(jsonPath("$.problemas[2].varianteId").value(deBorrador.getId()))
                .andExpect(jsonPath("$.problemas[3].varianteId").value(999999));
    }

    @Test
    void unaPrendaDespublicadaYaNoEstaDisponible() throws Exception {
        Producto remera = publicada("Remera", "20000");
        Variante variante = variante(remera, Talle.M, "Negro", 3);
        remera.despublicar();
        productos.save(remera);

        consultar(solicitud("Ana", "1123456789", item(variante, 1, "20000")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.problemas[0].tipo").value("NO_DISPONIBLE"));
    }

    @Test
    void validaLosDatosDeLaSolicitud() throws Exception {
        Variante variante = variante(publicada("Remera", "20000"), Talle.M, "Negro", 3);

        consultar(solicitud("Ana", "11 15 2345 6789", item(variante, 1, "20000")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.telefono").value(Telefono.MENSAJE_FORMATO));
        consultar(solicitud(" ", "1123456789", item(variante, 11, "20000")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.nombre").value("Completá este dato."))
                .andExpect(jsonPath("$.campos['items[0].cantidad']").value("Debe ser como máximo 10."));
        consultar(solicitud("Ana", "1123456789", item(variante, 1, "20000"), item(variante, 2, "20000")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.sinVariantesRepetidas").value("Hay prendas repetidas en el carrito."));
        consultar(solicitud("Ana", "1123456789"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.items").value("El carrito debe tener entre 1 y 30 prendas."));
    }

    @Test
    void limitaLosIntentosPorIpContandoTambienLosRechazados() throws Exception {
        Variante agotada = variante(publicada("Remera", "20000"), Talle.M, "Negro", 0);
        String cuerpo = solicitud("Ana", "1123456789", item(agotada, 1, "20000"));

        for (int i = 0; i < ConsultasWhatsapp.MAXIMO_POR_IP; i++) {
            consultar(cuerpo, "10.0.0.1").andExpect(status().isConflict());
        }
        consultar(cuerpo, "10.0.0.1")
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"));
        // Otra conexión no está afectada.
        consultar(cuerpo, "10.0.0.2").andExpect(status().isConflict());
    }

    @Test
    void sinTokenCsrfLaConsultaEsRechazada() throws Exception {
        mvc.perform(post("/api/catalogo/consultas").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
    }

    private Producto publicada(String nombre, String precio) {
        Producto producto = new Producto(nombre, null, remeras, new BigDecimal(precio));
        // Los datos de prueba se guardan directo: las reglas de publicación tienen sus propias pruebas.
        producto.publicar();
        return productos.save(producto);
    }

    private Variante variante(Producto producto, Talle talle, String color, int stock) {
        Variante variante = new Variante(producto, talle, color);
        variante.cambiarStock(stock);
        return variantes.save(variante);
    }

    private static String item(Variante variante, int cantidad, String precio) {
        return """
                {"varianteId": %d, "cantidad": %d, "precioMostrado": %s}""".formatted(variante.getId(), cantidad, precio);
    }

    private static String solicitud(String nombre, String telefono, String... items) {
        return """
                {"nombre": "%s", "telefono": "%s", "items": [%s]}""".formatted(nombre, telefono, String.join(",", items));
    }

    private ResultActions consultar(String cuerpo) throws Exception {
        return consultar(cuerpo, "127.0.0.1");
    }

    private ResultActions consultar(String cuerpo, String ip) throws Exception {
        return mvc.perform(post("/api/catalogo/consultas").with(tokenCsrf())
                .with(request -> {
                    request.setRemoteAddr(ip);
                    return request;
                })
                .contentType(MediaType.APPLICATION_JSON)
                .content(cuerpo));
    }

    /** Igual que en AccesoIntegracionTest: obtiene el token CSRF real consultando la sesión. */
    private RequestPostProcessor tokenCsrf() throws Exception {
        Cookie token = mvc.perform(get("/api/acceso/sesion")).andReturn().getResponse().getCookie("XSRF-TOKEN");
        assertThat(token).as("cookie XSRF-TOKEN").isNotNull();
        return request -> {
            request.setCookies(token);
            request.addHeader("X-XSRF-TOKEN", token.getValue());
            return request;
        };
    }
}
