package com.catalogoropa.ventas;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** Unidades de una venta que el administrador aceptó de vuelta y que vuelven al stock. */
@Entity
public class Devolucion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "venta_id")
    private Venta venta;

    @Column(length = 150)
    private String motivo;

    @Column(nullable = false, updatable = false)
    private Instant creadaEn;

    @OneToMany(mappedBy = "devolucion", cascade = CascadeType.ALL)
    @OrderBy("id")
    private List<ItemDevolucion> items = new ArrayList<>();

    protected Devolucion() {
        // Requerido por JPA.
    }

    Devolucion(Venta venta, String motivo) {
        this.venta = venta;
        this.motivo = motivo;
        this.creadaEn = Instant.now();
    }

    void agregarItem(ItemVenta itemVenta, int cantidad) {
        items.add(new ItemDevolucion(this, itemVenta, cantidad));
    }

    public Long getId() {
        return id;
    }

    public String getMotivo() {
        return motivo;
    }

    public Instant getCreadaEn() {
        return creadaEn;
    }

    public List<ItemDevolucion> getItems() {
        return List.copyOf(items);
    }
}
