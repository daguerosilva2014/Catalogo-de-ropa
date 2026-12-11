package com.catalogoropa.catalogo;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.catalogoropa.TestcontainersConfiguration;
import java.math.BigDecimal;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** Todas las solicitudes se hacen sin sesión, como un cliente del catálogo. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class CatalogoPublicoIntegracionTest {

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

    private Categoria remeras;
    private Categoria buzos;

    @BeforeEach
    void crearCategorias() {
        remeras = categorias.save(new Categoria("Remeras"));
        buzos = categorias.save(new Categoria("Buzos"));
    }

    @AfterEach
    void limpiar() {
        fotos.deleteAll();
        variantes.deleteAll();
        productos.deleteAll();
        categorias.deleteAll();
    }

    @Test
    void soloMuestraPrendasPublicadasYSusCategorias() throws Exception {
        Producto publicada = publicada("Remera", remeras, "1000");
        borrador("Buzo en preparación", buzos);
        Producto despublicada = publicada("Buzo viejo", buzos, "2000");
        despublicada.despublicar();
        productos.save(despublicada);
        categorias.save(new Categoria("Camperas"));

        consultar("/api/catalogo/productos")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].nombre").value(contains("Remera")))
                .andExpect(jsonPath("$[0].id").value(publicada.getId()));
        // Solo categorías con prendas publicadas.
        consultar("/api/catalogo/categorias").andExpect(jsonPath("$[*].nombre").value(contains("Remeras")));
    }

    @Test
    void elDetalleDeUnaPrendaNoPublicadaDa404() throws Exception {
        Producto enPreparacion = borrador("Buzo", buzos);

        consultar("/api/catalogo/productos/" + enPreparacion.getId())
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("La prenda no existe."));
        consultar("/api/catalogo/productos/999999").andExpect(status().isNotFound());
    }

    @Test
    void elDetalleMuestraDisponibilidadSinRevelarElStock() throws Exception {
        Producto remera = publicada("Remera", remeras, "1000");
        variante(remera, Talle.L, "Negro", 4);
        variante(remera, Talle.M, "Negro", 0);
        variante(remera, Talle.S, "Blanco", 1);
        foto(remera, "Negro", "negra.jpg");
        foto(remera, "Blanco", "blanca.jpg");

        consultar("/api/catalogo/productos/" + remera.getId())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.precio").value(1000.0))
                .andExpect(jsonPath("$.categoria.nombre").value("Remeras"))
                .andExpect(jsonPath("$.sinStock").value(false))
                .andExpect(jsonPath("$.variantes[*].color").value(contains("Blanco", "Negro", "Negro")))
                .andExpect(jsonPath("$.variantes[*].talle").value(contains("S", "M", "L")))
                .andExpect(jsonPath("$.variantes[*].disponible").value(contains(true, false, true)))
                .andExpect(jsonPath("$.variantes[0]").value(not(hasKey("stock"))))
                .andExpect(jsonPath("$.fotos[*].url").value(contains("/imagenes/negra.jpg", "/imagenes/blanca.jpg")))
                .andExpect(jsonPath("$").value(not(hasKey("estado"))));
    }

    @Test
    void laTarjetaIndicaSinStockYUsaLaPrimeraFotoComoPortada() throws Exception {
        Producto agotada = publicada("Remera", remeras, "1000");
        variante(agotada, Talle.M, "Negro", 0);
        foto(agotada, "Negro", "primera.jpg");
        foto(agotada, "Negro", "segunda.jpg");

        consultar("/api/catalogo/productos")
                .andExpect(jsonPath("$[0].sinStock").value(true))
                .andExpect(jsonPath("$[0].fotoUrl").value("/imagenes/primera.jpg"));
    }

    @Test
    void filtraPorCategoriaYPorRangoDePreciosInclusivo() throws Exception {
        publicada("Remera barata", remeras, "1000");
        publicada("Remera cara", remeras, "5000");
        publicada("Buzo", buzos, "3000");

        consultar("/api/catalogo/productos?categoria=" + remeras.getId())
                .andExpect(jsonPath("$[*].nombre").value(contains("Remera cara", "Remera barata")));
        consultar("/api/catalogo/productos?precioMin=1000&precioMax=3000")
                .andExpect(jsonPath("$[*].nombre").value(contains("Buzo", "Remera barata")));
        consultar("/api/catalogo/productos?categoria=" + remeras.getId() + "&precioMin=2000")
                .andExpect(jsonPath("$[*].nombre").value(contains("Remera cara")));
        consultar("/api/catalogo/productos?categoria=" + buzos.getId() + "&precioMax=2000")
                .andExpect(jsonPath("$").value(empty()));
    }

    @Test
    void elFiltroDeTalleSoloIncluyePrendasConEseTalleDisponible() throws Exception {
        Producto conM = publicada("Con M disponible", remeras, "1000");
        variante(conM, Talle.M, "Negro", 2);
        Producto mAgotado = publicada("Con M agotado", remeras, "1000");
        variante(mAgotado, Talle.M, "Negro", 0);
        variante(mAgotado, Talle.L, "Negro", 5);

        consultar("/api/catalogo/productos?talle=M").andExpect(jsonPath("$[*].nombre").value(contains("Con M disponible")));
        consultar("/api/catalogo/productos?talle=L").andExpect(jsonPath("$[*].nombre").value(contains("Con M agotado")));
    }

    @Test
    void rechazaFiltrosInvalidosConMensajesEnEspanol() throws Exception {
        consultar("/api/catalogo/productos?precioMin=5000&precioMax=1000")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.rangoDePrecios").value("El precio mínimo no puede ser mayor que el máximo."));
        consultar("/api/catalogo/productos?talle=XS")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.talle").value("El valor no es válido."));
        consultar("/api/catalogo/productos?precioMin=-1")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.precioMin").value("No puede ser negativo."));
    }

    private Producto publicada(String nombre, Categoria categoria, String precio) {
        Producto producto = new Producto(nombre, "Descripción", categoria, new BigDecimal(precio));
        // Los datos de prueba se guardan directo: las reglas de publicación tienen sus propias pruebas.
        producto.publicar();
        return productos.save(producto);
    }

    private Producto borrador(String nombre, Categoria categoria) {
        return productos.save(new Producto(nombre, null, categoria, null));
    }

    private void variante(Producto producto, Talle talle, String color, int stock) {
        Variante variante = new Variante(producto, talle, color);
        variante.cambiarStock(stock);
        variantes.save(variante);
    }

    private void foto(Producto producto, String color, String clave) {
        fotos.save(new Foto(producto, color, clave, "image/jpeg"));
    }

    private ResultActions consultar(String ruta) throws Exception {
        return mvc.perform(get(ruta));
    }
}
