package com.catalogoropa.mensajes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import java.time.Instant;

/** El texto que el administrador eligió para un mensaje. Si no existe, se usa el original del tipo. */
@Entity
class PlantillaMensaje {

    @Id
    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private TipoMensaje tipo;

    @Column(nullable = false, length = 1000)
    private String texto;

    @Column(nullable = false)
    private Instant actualizadaEn;

    protected PlantillaMensaje() {
        // Requerido por JPA.
    }

    PlantillaMensaje(TipoMensaje tipo, String texto) {
        this.tipo = tipo;
        cambiarTexto(texto);
    }

    void cambiarTexto(String texto) {
        this.texto = texto;
        this.actualizadaEn = Instant.now();
    }

    String getTexto() {
        return texto;
    }
}
