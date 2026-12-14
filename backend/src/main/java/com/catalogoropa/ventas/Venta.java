package com.catalogoropa.ventas;

import com.catalogoropa.catalogo.Variante;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** Una compra concretada. Sus ítems conservan los datos de la prenda tal como eran al venderla. */
@Entity
public class Venta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String compradorNombre;

    @Column(nullable = false, length = 20)
    private String compradorTelefono;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    private CanalVenta canal;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private EstadoVenta estado;

    @Column(nullable = false, updatable = false)
    private Instant creadaEn;

    private Instant anuladaEn;

    @OneToMany(mappedBy = "venta", cascade = CascadeType.ALL)
    @OrderBy("id")
    private List<ItemVenta> items = new ArrayList<>();

    protected Venta() {
        // Requerido por JPA.
    }

    Venta(String compradorNombre, String compradorTelefono, CanalVenta canal) {
        this.compradorNombre = compradorNombre;
        this.compradorTelefono = compradorTelefono;
        this.canal = canal;
        this.estado = EstadoVenta.CONFIRMADA;
        this.creadaEn = Instant.now();
    }

    /** Copia el nombre, talle, color y precio actuales de la variante. Quien llama ya comprobó que tiene precio. */
    void agregarItem(Variante variante, int cantidad) {
        items.add(new ItemVenta(this, variante, cantidad));
    }

    /** Quien llama comprueba antes que no esté anulada y repone el stock que elija el administrador. */
    void anular() {
        this.estado = EstadoVenta.ANULADA;
        this.anuladaEn = Instant.now();
    }

    public boolean estaAnulada() {
        return estado == EstadoVenta.ANULADA;
    }

    /** Suma de los subtotales guardados: no depende del precio actual de las prendas. */
    public BigDecimal getTotal() {
        return items.stream().map(ItemVenta::getSubtotal).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public Long getId() {
        return id;
    }

    public String getCompradorNombre() {
        return compradorNombre;
    }

    public String getCompradorTelefono() {
        return compradorTelefono;
    }

    public CanalVenta getCanal() {
        return canal;
    }

    public EstadoVenta getEstado() {
        return estado;
    }

    public Instant getCreadaEn() {
        return creadaEn;
    }

    public Instant getAnuladaEn() {
        return anuladaEn;
    }

    public List<ItemVenta> getItems() {
        return List.copyOf(items);
    }
}
