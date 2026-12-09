package com.catalogoropa.catalogo;

import com.catalogoropa.catalogo.FotoController.FotoRespuesta;
import com.catalogoropa.catalogo.Productos.DatosProducto;
import com.catalogoropa.catalogo.VarianteController.VarianteRespuesta;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Administración de prendas. Al estar bajo /api/admin, requiere la sesión del administrador. */
@RestController
@RequestMapping("/api/admin/productos")
public class ProductoController {

    private final Productos productos;
    private final Variantes variantes;
    private final Fotos fotos;
    private final Publicacion publicacion;

    public ProductoController(Productos productos, Variantes variantes, Fotos fotos, Publicacion publicacion) {
        this.productos = productos;
        this.variantes = variantes;
        this.fotos = fotos;
        this.publicacion = publicacion;
    }

    // En un borrador solo el nombre es obligatorio; el resto se exige al publicar.
    public record SolicitudProducto(
            @NotBlank @Size(max = 120) String nombre,
            @Size(max = 2000) String descripcion,
            Long categoriaId,
            @Positive @Digits(integer = 10, fraction = 2) BigDecimal precio) {

        DatosProducto comoDatos() {
            return new DatosProducto(nombre, descripcion, categoriaId, precio);
        }
    }

    public record CategoriaResumen(Long id, String nombre) {
        static CategoriaResumen de(Categoria categoria) {
            return categoria == null ? null : new CategoriaResumen(categoria.getId(), categoria.getNombre());
        }
    }

    public record ProductoRespuesta(Long id, String nombre, String descripcion, CategoriaResumen categoria,
            BigDecimal precio, EstadoPublicacion estado) {
        static ProductoRespuesta de(Producto producto) {
            return new ProductoRespuesta(producto.getId(), producto.getNombre(), producto.getDescripcion(),
                    CategoriaResumen.de(producto.getCategoria()), producto.getPrecio(), producto.getEstado());
        }
    }

    /**
     * La prenda con sus variantes y fotos, para su pantalla de administración. {@code requisitosFaltantes}
     * indica qué falta para poder publicarla (vacío si se puede).
     */
    public record ProductoDetalle(Long id, String nombre, String descripcion, CategoriaResumen categoria,
            BigDecimal precio, EstadoPublicacion estado, List<VarianteRespuesta> variantes,
            List<FotoRespuesta> fotos, List<String> requisitosFaltantes) {
    }

    @GetMapping
    public List<ProductoRespuesta> listar() {
        return productos.listar().stream().map(ProductoRespuesta::de).toList();
    }

    @GetMapping("/{id}")
    public ProductoDetalle obtener(@PathVariable Long id) {
        return detalle(productos.obtener(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProductoDetalle crear(@Valid @RequestBody SolicitudProducto solicitud) {
        return detalle(productos.crear(solicitud.comoDatos()));
    }

    @PutMapping("/{id}")
    public ProductoDetalle modificar(@PathVariable Long id, @Valid @RequestBody SolicitudProducto solicitud) {
        productos.modificar(id, solicitud.comoDatos());
        return obtener(id);
    }

    /** Responde 422 con la lista de lo que falta si la prenda no cumple los requisitos. */
    @PostMapping("/{id}/publicar")
    public ProductoDetalle publicar(@PathVariable Long id) {
        publicacion.publicar(id);
        return obtener(id);
    }

    @PostMapping("/{id}/despublicar")
    public ProductoDetalle despublicar(@PathVariable Long id) {
        publicacion.despublicar(id);
        return obtener(id);
    }

    @ExceptionHandler(PublicacionIncompletaException.class)
    ProblemDetail publicacionIncompleta(PublicacionIncompletaException e) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_ENTITY, e.getMessage());
        problema.setTitle("No se puede publicar");
        problema.setProperty("errores", e.getFaltantes());
        return problema;
    }

    private ProductoDetalle detalle(Producto producto) {
        List<Variante> deLaPrenda = variantes.deProducto(producto);
        List<Foto> fotosDeLaPrenda = fotos.deProducto(producto);
        return new ProductoDetalle(producto.getId(), producto.getNombre(), producto.getDescripcion(),
                CategoriaResumen.de(producto.getCategoria()), producto.getPrecio(), producto.getEstado(),
                deLaPrenda.stream().map(VarianteRespuesta::de).toList(),
                fotosDeLaPrenda.stream().map(f -> new FotoRespuesta(f.getId(), f.getColor(), fotos.url(f))).toList(),
                RequisitosPublicacion.faltantes(producto, deLaPrenda, fotosDeLaPrenda));
    }
}
