package com.catalogoropa.catalogo;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Administración de categorías. Al estar bajo /api/admin, requiere la sesión del administrador. */
@RestController
@RequestMapping("/api/admin/categorias")
public class CategoriaController {

    private final Categorias categorias;

    public CategoriaController(Categorias categorias) {
        this.categorias = categorias;
    }

    public record DatosCategoria(@NotBlank @Size(max = 50) String nombre) {
    }

    // Lo que ve el frontend: no expone la entidad JPA directamente.
    public record CategoriaRespuesta(Long id, String nombre) {
        static CategoriaRespuesta de(Categoria categoria) {
            return new CategoriaRespuesta(categoria.getId(), categoria.getNombre());
        }
    }

    @GetMapping
    public List<CategoriaRespuesta> listar() {
        return categorias.listar().stream().map(CategoriaRespuesta::de).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CategoriaRespuesta crear(@Valid @RequestBody DatosCategoria datos) {
        return CategoriaRespuesta.de(categorias.crear(datos.nombre()));
    }

    @PutMapping("/{id}")
    public CategoriaRespuesta renombrar(@PathVariable Long id, @Valid @RequestBody DatosCategoria datos) {
        return CategoriaRespuesta.de(categorias.renombrar(id, datos.nombre()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long id) {
        categorias.eliminar(id);
    }
}
