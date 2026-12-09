package com.catalogoropa.inventario;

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
import java.time.Instant;

/** Un cambio en el stock de una variante. Los movimientos no se modifican ni se eliminan: son el historial. */
@Entity
public class MovimientoStock {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "variante_id")
    private Variante variante;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private TipoMovimiento tipo;

    // Positivo si entran unidades, negativo si salen.
    @Column(nullable = false)
    private int cambio;

    @Column(nullable = false)
    private int stockResultante;

    @Column(length = 200)
    private String motivo;

    @Column(nullable = false, updatable = false)
    private Instant creadoEn;

    protected MovimientoStock() {
        // Requerido por JPA.
    }

    MovimientoStock(Variante variante, TipoMovimiento tipo, int cambio, int stockResultante, String motivo) {
        this.variante = variante;
        this.tipo = tipo;
        this.cambio = cambio;
        this.stockResultante = stockResultante;
        this.motivo = motivo;
        this.creadoEn = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public Variante getVariante() {
        return variante;
    }

    public TipoMovimiento getTipo() {
        return tipo;
    }

    public int getCambio() {
        return cambio;
    }

    public int getStockResultante() {
        return stockResultante;
    }

    public String getMotivo() {
        return motivo;
    }

    public Instant getCreadoEn() {
        return creadoEn;
    }
}
