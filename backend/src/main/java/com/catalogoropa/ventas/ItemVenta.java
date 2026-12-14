package com.catalogoropa.ventas;

import com.catalogoropa.catalogo.Talle;
import com.catalogoropa.catalogo.Variante;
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

/**
 * Una variante vendida dentro de una venta. Nombre, talle, color y precio son copias: la referencia a la
 * variante sirve para reponer stock en devoluciones, no para mostrar la venta.
 */
@Entity
public class ItemVenta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "venta_id")
    private Venta venta;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "variante_id")
    private Variante variante;

    @Column(nullable = false, length = 120)
    private String nombrePrenda;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 3)
    private Talle talle;

    @Column(nullable = false, length = 30)
    private String color;

    @Column(nullable = false)
    private int cantidad;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal precioUnitario;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal subtotal;

    protected ItemVenta() {
        // Requerido por JPA.
    }

    ItemVenta(Venta venta, Variante variante, int cantidad) {
        this.venta = venta;
        this.variante = variante;
        this.nombrePrenda = variante.getProducto().getNombre();
        this.talle = variante.getTalle();
        this.color = variante.getColor();
        this.cantidad = cantidad;
        this.precioUnitario = variante.getProducto().getPrecio();
        this.subtotal = precioUnitario.multiply(BigDecimal.valueOf(cantidad));
    }

    public Long getId() {
        return id;
    }

    public Variante getVariante() {
        return variante;
    }

    public String getNombrePrenda() {
        return nombrePrenda;
    }

    public Talle getTalle() {
        return talle;
    }

    public String getColor() {
        return color;
    }

    public int getCantidad() {
        return cantidad;
    }

    public BigDecimal getPrecioUnitario() {
        return precioUnitario;
    }

    public BigDecimal getSubtotal() {
        return subtotal;
    }
}
