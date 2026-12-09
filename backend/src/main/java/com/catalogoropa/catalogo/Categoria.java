package com.catalogoropa.catalogo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

/** Agrupa prendas del mismo tipo en el catálogo, por ejemplo «Remeras» o «Buzos». */
@Entity
public class Categoria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 50)
    private String nombre;

    protected Categoria() {
        // Requerido por JPA.
    }

    public Categoria(String nombre) {
        this.nombre = nombre;
    }

    public void renombrar(String nombre) {
        this.nombre = nombre;
    }

    public Long getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }
}
