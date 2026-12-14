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

    /** Unidades que todavía se pueden devolver de un ítem. */
    public int disponiblesParaDevolver(ItemVenta item) {
        return item.getCantidad() - devueltas(item);
    }
}
