package com.catalogoropa.inventario;

import com.catalogoropa.catalogo.Variante;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface MovimientoStockRepository extends JpaRepository<MovimientoStock, Long> {

    boolean existsByVariante(Variante variante);

    // La variante se trae en la misma consulta para mostrar su talle y color sin una consulta por fila.
    // countQuery: para contar el total de páginas no hace falta traer las variantes.
    @Query(value = """
            select m from MovimientoStock m join fetch m.variante v
            where v.producto.id = :productoId
            order by m.creadoEn desc, m.id desc""",
            countQuery = "select count(m) from MovimientoStock m where m.variante.producto.id = :productoId")
    Page<MovimientoStock> findByProducto(Long productoId, Pageable pagina);
}
