package com.catalogoropa.catalogo;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface VarianteRepository extends JpaRepository<Variante, Long> {

    List<Variante> findByProducto(Producto producto);

    List<Variante> findByProductoIn(List<Producto> productos);

    /**
     * Lee la variante bloqueando su fila (SELECT ... FOR UPDATE) hasta que termine la transacción.
     * Otra operación de stock sobre la misma variante espera, y luego lee el stock ya actualizado (ADR 0003).
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select v from Variante v where v.id = :id")
    Optional<Variante> findByIdParaActualizarStock(Long id);
}
