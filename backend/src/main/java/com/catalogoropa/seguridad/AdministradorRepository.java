package com.catalogoropa.seguridad;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AdministradorRepository extends JpaRepository<Administrador, Long> {

    // Recibe el correo ya normalizado (ver Administrador.normalizarCorreo).
    Optional<Administrador> findByCorreo(String correo);
}
