package com.catalogoropa.catalogo;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface CategoriaRepository extends JpaRepository<Categoria, Long> {

    @Query("select c from Categoria c order by lower(c.nombre)")
    List<Categoria> findAllOrdenadas();

    // Compara igual que el índice único de la base: sin distinguir mayúsculas.
    @Query("select count(c) > 0 from Categoria c where lower(c.nombre) = lower(:nombre) and (:excluirId is null or c.id <> :excluirId)")
    boolean existeConNombre(String nombre, Long excluirId);
}
