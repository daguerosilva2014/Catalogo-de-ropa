package com.catalogoropa.mensajes;

import org.springframework.data.jpa.repository.JpaRepository;

interface PlantillaMensajeRepository extends JpaRepository<PlantillaMensaje, TipoMensaje> {
}
