package com.catalogoropa.ventas;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface VentaRepository extends JpaRepository<Venta, Long> {

    // Los ítems se traen en la misma consulta: fuera de la transacción ya no se pueden cargar (open-in-view=false).
    @Query("select v from Venta v left join fetch v.items where v.id = :id")
    Optional<Venta> findByIdConItems(Long id);
}
