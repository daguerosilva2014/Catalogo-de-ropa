package com.catalogoropa.catalogo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import java.time.Instant;

/**
 * Referencia a una foto de una prenda y un color. El archivo está en el almacenamiento de imágenes,
 * guardado con la clave.
 */
@Entity
public class Foto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "producto_id")
    private Producto producto;

    @Column(nullable = false, length = 30)
    private String color;

    @Column(nullable = false, unique = true, length = 100, updatable = false)
    private String clave;

    @Column(nullable = false, length = 20, updatable = false)
    private String tipoContenido;

    @Column(nullable = false, updatable = false)
    private Instant creadoEn;

    protected Foto() {
        // Requerido por JPA.
    }

    public Foto(Producto producto, String color, String clave, String tipoContenido) {
        this.producto = producto;
        this.color = color;
        this.clave = clave;
        this.tipoContenido = tipoContenido;
        this.creadoEn = Instant.now();
    }

    public void renombrarColor(String color) {
        this.color = color;
    }

    public Long getId() {
        return id;
    }

    public Producto getProducto() {
        return producto;
    }

    public String getColor() {
        return color;
    }

    public String getClave() {
        return clave;
    }

    public String getTipoContenido() {
        return tipoContenido;
    }
}
