package com.catalogoropa.ventas;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface DevolucionRepository extends JpaRepository<Devolucion, Long> {

    // Con sus ítems en la misma consulta, por open-in-view=false. "distinct" evita repetir la devolución por ítem.
    @Query("""
            select distinct d from Devolucion d left join fetch d.items
            where d.venta.id = :ventaId
            order by d.creadaEn, d.id""")
    List<Devolucion> findByVentaConItems(Long ventaId);
}
