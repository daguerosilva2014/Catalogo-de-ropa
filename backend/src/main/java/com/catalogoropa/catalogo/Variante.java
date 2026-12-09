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

/**
 * Una combinación de prenda, talle y color, con su propio stock. El precio es el de la prenda.
 *
 * <p>El stock solo se modifica desde el módulo de inventario, que registra cada cambio como un movimiento.
 */
@Entity
public class Variante {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "producto_id")
    private Producto producto;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 3)
    private Talle talle;

    @Column(nullable = false, length = 30)
    private String color;

    @Column(nullable = false)
    private int stock;

    protected Variante() {
        // Requerido por JPA.
    }

    /** Se crea sin unidades: el stock inicial se registra después como movimiento de inventario. */
    public Variante(Producto producto, Talle talle, String color) {
        this.producto = producto;
        this.talle = talle;
        this.color = color;
        this.stock = 0;
    }

    public void renombrarColor(String color) {
        this.color = color;
    }

    /**
     * Cambia el stock. Lo usa únicamente el módulo de inventario, junto con el registro del movimiento.
     * La regla de no quedar en negativo también la protege la base de datos.
     */
    public void cambiarStock(int nuevoStock) {
        if (nuevoStock < 0) {
            throw new IllegalArgumentException("El stock no puede quedar negativo");
        }
        this.stock = nuevoStock;
    }

    public Long getId() {
        return id;
    }

    public Producto getProducto() {
        return producto;
    }

    public Talle getTalle() {
        return talle;
    }

    public String getColor() {
        return color;
    }

    public int getStock() {
        return stock;
    }
}
