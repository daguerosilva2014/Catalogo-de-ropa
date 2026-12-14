package com.catalogoropa.inventario;

/** Origen de un cambio de stock. VENTA, DEVOLUCION y ANULACION se registran desde el módulo de ventas. */
public enum TipoMovimiento {
    CARGA_INICIAL,
    INGRESO,
    AJUSTE,
    VENTA,
    DEVOLUCION,
    ANULACION
}
