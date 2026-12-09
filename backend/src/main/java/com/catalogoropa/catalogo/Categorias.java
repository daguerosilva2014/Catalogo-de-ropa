package com.catalogoropa.catalogo;

import com.catalogoropa.comun.ConflictoException;
import com.catalogoropa.comun.RecursoNoEncontradoException;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Alta, modificación, consulta y eliminación de categorías. */
@Service
public class Categorias {

    private final CategoriaRepository repositorio;
    private final ProductoRepository productos;

    public Categorias(CategoriaRepository repositorio, ProductoRepository productos) {
        this.repositorio = repositorio;
        this.productos = productos;
    }

    @Transactional(readOnly = true)
    public List<Categoria> listar() {
        return repositorio.findAllOrdenadas();
    }

    @Transactional
    public Categoria crear(String nombre) {
        String limpio = nombre.trim();
        verificarNombreDisponible(limpio, null);
        return guardar(new Categoria(limpio));
    }

    @Transactional
    public Categoria renombrar(Long id, String nombre) {
        Categoria categoria = buscar(id);
        String limpio = nombre.trim();
        // Se excluye la propia categoría: así se puede cambiar solo mayúsculas («remeras» → «Remeras»).
        verificarNombreDisponible(limpio, id);
        categoria.renombrar(limpio);
        return guardar(categoria);
    }

    @Transactional
    public void eliminar(Long id) {
        Categoria categoria = buscar(id);
        // La clave foránea de producto también lo impide; esta verificación da un mensaje claro.
        if (productos.existsByCategoria(categoria)) {
            throw new ConflictoException("No se puede eliminar «" + categoria.getNombre()
                    + "» porque tiene prendas. Cambiá la categoría de esas prendas primero.");
        }
        repositorio.delete(categoria);
    }

    private Categoria buscar(Long id) {
        return repositorio.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("La categoría no existe."));
    }

    private void verificarNombreDisponible(String nombre, Long excluirId) {
        if (repositorio.existeConNombre(nombre, excluirId)) {
            throw new ConflictoException(mensajeDuplicado(nombre));
        }
    }

    // La verificación anterior cubre el caso habitual. Si dos solicitudes simultáneas pasan la verificación
    // con el mismo nombre, el índice único de la base rechaza la segunda y se informa el mismo mensaje.
    private Categoria guardar(Categoria categoria) {
        try {
            return repositorio.saveAndFlush(categoria);
        } catch (DataIntegrityViolationException e) {
            throw new ConflictoException(mensajeDuplicado(categoria.getNombre()));
        }
    }

    private static String mensajeDuplicado(String nombre) {
        return "Ya existe una categoría llamada «" + nombre + "».";
    }
}
