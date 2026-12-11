package com.catalogoropa.catalogo;

import com.catalogoropa.catalogo.CatalogoPublico.Filtros;
import com.catalogoropa.catalogo.CatalogoPublico.PrendaPublica;
import com.catalogoropa.catalogo.ProductoController.CategoriaResumen;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Catálogo público: no requiere sesión. Las respuestas son propias del catálogo y no incluyen datos internos,
 * como el estado de publicación o la cantidad de stock (el negocio prefiere no revelarla).
 */
@RestController
@RequestMapping("/api/catalogo")
public class CatalogoPublicoController {

    private final CatalogoPublico catalogo;
    private final Fotos fotos;

    public CatalogoPublicoController(CatalogoPublico catalogo, Fotos fotos) {
        this.catalogo = catalogo;
        this.fotos = fotos;
    }

    /** Los filtros llegan como parámetros de la URL: ?categoria=1&precioMin=1000&precioMax=5000&talle=M. */
    public record SolicitudFiltros(
            Long categoria,
            @PositiveOrZero @Digits(integer = 10, fraction = 2) BigDecimal precioMin,
            @PositiveOrZero @Digits(integer = 10, fraction = 2) BigDecimal precioMax,
            Talle talle) {

        @AssertTrue(message = "El precio mínimo no puede ser mayor que el máximo.")
        public boolean isRangoDePrecios() {
            return precioMin == null || precioMax == null || precioMin.compareTo(precioMax) <= 0;
        }

        Filtros comoFiltros() {
            return new Filtros(categoria, precioMin, precioMax, talle);
        }
    }

    public record ProductoTarjeta(Long id, String nombre, CategoriaResumen categoria, BigDecimal precio,
            String fotoUrl, boolean sinStock) {
    }

    /** Disponible: tiene al menos una unidad. No se informa cuántas. */
    public record VariantePublica(Long id, Talle talle, String color, boolean disponible) {
    }

    public record FotoPublica(String color, String url) {
    }

    public record ProductoPublicoDetalle(Long id, String nombre, String descripcion, CategoriaResumen categoria,
            BigDecimal precio, boolean sinStock, List<VariantePublica> variantes, List<FotoPublica> fotos) {
    }

    @GetMapping("/categorias")
    public List<CategoriaResumen> categorias() {
        return catalogo.categorias().stream().map(CategoriaResumen::de).toList();
    }

    @GetMapping("/productos")
    public List<ProductoTarjeta> productos(@Valid SolicitudFiltros filtros) {
        return catalogo.listar(filtros.comoFiltros()).stream().map(this::tarjeta).toList();
    }

    @GetMapping("/productos/{id}")
    public ProductoPublicoDetalle detalle(@PathVariable Long id) {
        PrendaPublica prenda = catalogo.detalle(id);
        Producto producto = prenda.producto();
        List<VariantePublica> variantes = prenda.variantes().stream()
                .sorted(Variantes.POR_COLOR_Y_TALLE)
                .map(v -> new VariantePublica(v.getId(), v.getTalle(), v.getColor(), v.getStock() > 0))
                .toList();
        List<FotoPublica> fotosPublicas = prenda.fotos().stream()
                .map(f -> new FotoPublica(f.getColor(), fotos.url(f)))
                .toList();
        return new ProductoPublicoDetalle(producto.getId(), producto.getNombre(), producto.getDescripcion(),
                CategoriaResumen.de(producto.getCategoria()), producto.getPrecio(), prenda.sinStock(), variantes,
                fotosPublicas);
    }

    private ProductoTarjeta tarjeta(PrendaPublica prenda) {
        Producto producto = prenda.producto();
        String portada = prenda.fotos().isEmpty() ? null : fotos.url(prenda.fotos().get(0));
        return new ProductoTarjeta(producto.getId(), producto.getNombre(),
                CategoriaResumen.de(producto.getCategoria()), producto.getPrecio(), portada, prenda.sinStock());
    }
}
