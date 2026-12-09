package com.catalogoropa.seguridad;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

public interface TokenRecuperacionRepository extends JpaRepository<TokenRecuperacion, Long> {

    // Bloquea la fila hasta el fin de la transacción: si llegan dos confirmaciones con el mismo token
    // a la vez, la segunda espera y ya lo ve usado.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<TokenRecuperacion> findByHashToken(String hashToken);

    @Transactional
    @Modifying
    @Query("delete from TokenRecuperacion t where t.administrador = :administrador and t.usadoEn is null")
    void eliminarNoUsados(Administrador administrador);
}
