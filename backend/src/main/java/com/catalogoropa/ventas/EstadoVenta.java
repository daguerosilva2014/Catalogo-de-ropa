package com.catalogoropa.ventas;

/** Las ventas se registran ya confirmadas (no existen ventas en borrador) y se anulan si se cargaron por error. */
public enum EstadoVenta {
    CONFIRMADA,
    ANULADA
}
