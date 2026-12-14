package com.catalogoropa.ventas;

import java.util.List;

/** Una venta con sus devoluciones. Las unidades devueltas se calculan a partir de ellas, no se guardan aparte. */
public record DetalleVenta(Venta venta, List<Devolucion> devoluciones) {

    public int devueltas(ItemVenta item) {
        return devoluciones.stream()
                .flatMap(devolucion -> devolucion.getItems().stream())
                .filter(devuelto -> devuelto.getItemVenta().getId().equals(item.getId()))
                .mapToInt(ItemDevolucion::getCantidad)
                .sum();
    }

    /** Unidades vendidas que no se devolvieron: el máximo que se puede devolver o reponer al anular. */
    public int sinDevolver(ItemVenta item) {
        return item.getCantidad() - devueltas(item);
    }

    /** Una venta anulada no admite devoluciones. */
    public int disponiblesParaDevolver(ItemVenta item) {
        return venta.estaAnulada() ? 0 : sinDevolver(item);
    }
}
