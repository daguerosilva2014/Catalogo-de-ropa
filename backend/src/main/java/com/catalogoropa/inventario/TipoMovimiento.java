package com.catalogoropa.inventario;

/** Origen de un cambio de stock. VENTA y DEVOLUCION se registrarán desde el módulo de ventas. */
public enum TipoMovimiento {
    CARGA_INICIAL,
    INGRESO,
    AJUSTE,
    VENTA,
    DEVOLUCION
}
