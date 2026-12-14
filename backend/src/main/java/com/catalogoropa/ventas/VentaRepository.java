package com.catalogoropa.ventas;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface VentaRepository extends JpaRepository<Venta, Long> {

    // Los ítems se traen en la misma consulta: fuera de la transacción ya no se pueden cargar (open-in-view=false).
    @Query("select v from Venta v left join fetch v.items where v.id = :id")
    Optional<Venta> findByIdConItems(Long id);

    /**
     * Lee la venta bloqueando su fila (SELECT ... FOR UPDATE) hasta que termine la transacción, para que dos
     * devoluciones o anulaciones de la misma venta no se crucen. No trae los ítems en la misma consulta:
     * PostgreSQL no permite FOR UPDATE sobre el lado opcional de un LEFT JOIN. Se cargan después, en la
     * misma transacción.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select v from Venta v where v.id = :id")
    Optional<Venta> findByIdParaActualizar(Long id);

    /**
     * Ventas de la más reciente a la más antigua, filtradas por nombre (sin distinguir mayúsculas) o por teléfono.
     * Los patrones ya llegan armados para LIKE, con los caracteres especiales escapados.
     */
    @Query(value = """
            select new com.catalogoropa.ventas.VentaResumen(v.id, v.creadaEn, v.compradorNombre,
                v.compradorTelefono, v.canal, v.estado, sum(i.subtotal))
            from Venta v join v.items i
            where lower(v.compradorNombre) like :patronNombre escape '\\'
               or v.compradorTelefono like :patronTelefono escape '\\'
            group by v.id
            order by v.creadaEn desc, v.id desc""",
            countQuery = """
            select count(v) from Venta v
            where lower(v.compradorNombre) like :patronNombre escape '\\'
               or v.compradorTelefono like :patronTelefono escape '\\'""")
    Page<VentaResumen> buscar(String patronNombre, String patronTelefono, Pageable pagina);
}
