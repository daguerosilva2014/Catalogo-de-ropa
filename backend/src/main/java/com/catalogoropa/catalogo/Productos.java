package com.catalogoropa.catalogo;

import com.catalogoropa.comun.ConflictoException;
import com.catalogoropa.comun.RecursoNoEncontradoException;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Alta, modificación y consulta de prendas. */
@Service
public class Productos {

    /** Lo que el administrador completa en el formulario de la prenda. */
    public record DatosProducto(String nombre, String descripcion, Long categoriaId, BigDecimal precio) {
    }

    private final ProductoRepository productos;
    private final CategoriaRepository categorias;
    private final Publicacion publicacion;

    public Productos(ProductoRepository productos, CategoriaRepository categorias, Publicacion publicacion) {
        this.productos = productos;
        this.categorias = categorias;
        this.publicacion = publicacion;
    }

    @Transactional(readOnly = true)
    public List<Producto> listar() {
        return productos.findAllConCategoria();
    }

    @Transactional(readOnly = true)
    public Producto obtener(Long id) {
        return productos.findByIdConCategoria(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("La prenda no existe."));
    }

    @Transactional
    public Producto crear(DatosProducto datos) {
        return productos.save(new Producto(datos.nombre().trim(), descripcionLimpia(datos.descripcion()),
                categoria(datos.categoriaId()), datos.precio()));
    }

    /**
     * Para mostrar el resultado, se vuelve a consultar con {@link #obtener}: la prenda bloqueada se lee sin su
     * categoría, que ya no se puede cargar cuando termina la transacción.
     */
    @Transactional
    public void modificar(Long id, DatosProducto datos) {
        Producto producto = publicacion.bloquear(id);
        producto.modificar(datos.nombre().trim(), descripcionLimpia(datos.descripcion()),
                categoria(datos.categoriaId()), datos.precio());
        publicacion.verificarQueSigueCompleta(producto);
    }

    private Categoria categoria(Long categoriaId) {
        if (categoriaId == null) {
            return null;
        }
        // El formulario elige entre las categorías existentes: esto solo ocurre si alguien la eliminó
        // mientras el formulario estaba abierto.
        return categorias.findById(categoriaId)
                .orElseThrow(() -> new ConflictoException("La categoría elegida ya no existe."));
    }

    // Una descripción con solo espacios equivale a no tener descripción.
    private static String descripcionLimpia(String descripcion) {
        return descripcion == null || descripcion.isBlank() ? null : descripcion.trim();
    }
}
