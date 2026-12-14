package com.catalogoropa.ventas;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;

/** Cuántas unidades de un ítem de la venta se devuelven. Los datos de la prenda están en el ítem de venta. */
@Entity
public class ItemDevolucion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "devolucion_id")
    private Devolucion devolucion;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "item_venta_id")
    private ItemVenta itemVenta;

    @Column(nullable = false)
    private int cantidad;

    protected ItemDevolucion() {
        // Requerido por JPA.
    }

    ItemDevolucion(Devolucion devolucion, ItemVenta itemVenta, int cantidad) {
        this.devolucion = devolucion;
        this.itemVenta = itemVenta;
        this.cantidad = cantidad;
    }

    public ItemVenta getItemVenta() {
        return itemVenta;
    }

    public int getCantidad() {
        return cantidad;
    }
}
