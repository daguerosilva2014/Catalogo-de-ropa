package com.catalogoropa.catalogo;

import com.catalogoropa.comun.ConflictoException;
import com.catalogoropa.comun.RecursoNoEncontradoException;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Publicar y despublicar prendas, y proteger las publicadas para que no queden incompletas.
 *
 * <p>Las operaciones que pueden dejar incompleta una prenda (modificar sus datos, eliminar una variante o
 * una foto, agregar una variante) siguen estos pasos dentro de su transacción:
 * <ol>
 *   <li>{@link #bloquear}: bloquea la fila de la prenda, así no se cruzan con una publicación simultánea;</li>
 *   <li>aplican su cambio;</li>
 *   <li>{@link #verificarQueSigueCompleta}: si la prenda está publicada y ya no cumple los requisitos, lanza
 *   una excepción y la transacción deshace el cambio.</li>
 * </ol>
 */
@Service
public class Publicacion {

    private final ProductoRepository productos;
    private final VarianteRepository variantes;
    private final FotoRepository fotos;

    public Publicacion(ProductoRepository productos, VarianteRepository variantes, FotoRepository fotos) {
        this.productos = productos;
        this.variantes = variantes;
        this.fotos = fotos;
    }

    @Transactional
    public void publicar(Long productoId) {
        Producto producto = bloquear(productoId);
        List<String> faltantes = faltantes(producto);
        if (!faltantes.isEmpty()) {
            throw new PublicacionIncompletaException(faltantes);
        }
        producto.publicar();
    }

    @Transactional
    public void despublicar(Long productoId) {
        bloquear(productoId).despublicar();
    }

    /** Debe ser lo primero que lee la transacción, para trabajar con el estado actual de la prenda. */
    @Transactional(propagation = Propagation.MANDATORY)
    public Producto bloquear(Long productoId) {
        return productos.findByIdParaActualizar(productoId)
                .orElseThrow(() -> new RecursoNoEncontradoException("La prenda no existe."));
    }

    /** Se llama después de aplicar el cambio, en la misma transacción. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void verificarQueSigueCompleta(Producto producto) {
        if (!producto.estaPublicado()) {
            return;
        }
        // Las consultas ven los cambios pendientes: Hibernate los envía a la base antes de consultar.
        List<String> faltantes = faltantes(producto);
        if (!faltantes.isEmpty()) {
            throw new ConflictoException("No se puede hacer este cambio porque la prenda está publicada y "
                    + "quedaría incompleta. " + String.join(" ", faltantes)
                    + " Si necesitás hacerlo, despublicala primero.");
        }
    }

    private List<String> faltantes(Producto producto) {
        return RequisitosPublicacion.faltantes(producto, variantes.findByProducto(producto),
                fotos.findByProducto(producto));
    }
}
