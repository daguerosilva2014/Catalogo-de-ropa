package com.catalogoropa.catalogo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * Una prenda del catálogo. El precio es único para todas sus variantes.
 * Mientras es un borrador puede estar incompleta: solo el nombre es obligatorio.
 */
@Entity
public class Producto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String nombre;

    @Column(length = 2000)
    private String descripcion;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "categoria_id")
    private Categoria categoria;

    @Column(precision = 12, scale = 2)
    private BigDecimal precio;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    private EstadoPublicacion estado;

    @Column(nullable = false, updatable = false)
    private Instant creadoEn;

    @Column(nullable = false)
    private Instant actualizadoEn;

    protected Producto() {
        // Requerido por JPA.
    }

    /** Toda prenda nueva empieza como borrador. */
    public Producto(String nombre, String descripcion, Categoria categoria, BigDecimal precio) {
        this.nombre = nombre;
        this.descripcion = descripcion;
        this.categoria = categoria;
        this.precio = precio;
        this.estado = EstadoPublicacion.BORRADOR;
        this.creadoEn = Instant.now();
        this.actualizadoEn = this.creadoEn;
    }

    public void modificar(String nombre, String descripcion, Categoria categoria, BigDecimal precio) {
        this.nombre = nombre;
        this.descripcion = descripcion;
        this.categoria = categoria;
        this.precio = precio;
        this.actualizadoEn = Instant.now();
    }

    /** Quien llama debe comprobar antes los requisitos de publicación ({@link Publicacion}). */
    public void publicar() {
        if (estado != EstadoPublicacion.PUBLICADO) {
            estado = EstadoPublicacion.PUBLICADO;
            actualizadoEn = Instant.now();
        }
    }

    /** Un borrador sigue siendo borrador: solo una prenda publicada pasa a despublicada. */
    public void despublicar() {
        if (estado == EstadoPublicacion.PUBLICADO) {
            estado = EstadoPublicacion.DESPUBLICADO;
            actualizadoEn = Instant.now();
        }
    }

    public boolean estaPublicado() {
        return estado == EstadoPublicacion.PUBLICADO;
    }

    public Long getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public Categoria getCategoria() {
        return categoria;
    }

    public BigDecimal getPrecio() {
        return precio;
    }

    public EstadoPublicacion getEstado() {
        return estado;
    }

    public Instant getActualizadoEn() {
        return actualizadoEn;
    }
}
