package com.catalogoropa.catalogo;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ProductoRepository extends JpaRepository<Producto, Long> {

    // "join fetch" trae la categoría en la misma consulta: sin él, mostrar la lista haría una consulta
    // extra por cada prenda para obtener su categoría (el problema "N+1").
    @Query("select p from Producto p left join fetch p.categoria order by p.actualizadoEn desc, p.id desc")
    List<Producto> findAllConCategoria();

    @Query("select p from Producto p left join fetch p.categoria where p.id = :id")
    Optional<Producto> findByIdConCategoria(Long id);

    boolean existsByCategoria(Categoria categoria);
}
