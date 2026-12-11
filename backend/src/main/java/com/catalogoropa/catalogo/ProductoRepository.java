package com.catalogoropa.catalogo;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface ProductoRepository extends JpaRepository<Producto, Long> {

    // "join fetch" trae la categoría en la misma consulta: sin él, mostrar la lista haría una consulta
    // extra por cada prenda para obtener su categoría (el problema "N+1").
    @Query("select p from Producto p left join fetch p.categoria order by p.actualizadoEn desc, p.id desc")
    List<Producto> findAllConCategoria();

    @Query("select p from Producto p left join fetch p.categoria where p.id = :id")
    Optional<Producto> findByIdConCategoria(Long id);

    boolean existsByCategoria(Categoria categoria);

    @Query("select p from Producto p left join fetch p.categoria where p.estado = :estado order by p.id desc")
    List<Producto> findByEstadoConCategoria(EstadoPublicacion estado);

    /**
     * Lee la prenda bloqueando su fila (SELECT ... FOR UPDATE) hasta que termine la transacción. Lo usan las
     * operaciones que pueden cambiar si la prenda cumple los requisitos de publicación, para que no se
     * crucen (por ejemplo, publicar mientras se elimina su última foto). Sin "join fetch": PostgreSQL no
     * permite bloquear el lado opcional de un "left join".
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Producto p where p.id = :id")
    Optional<Producto> findByIdParaActualizar(Long id);
}
