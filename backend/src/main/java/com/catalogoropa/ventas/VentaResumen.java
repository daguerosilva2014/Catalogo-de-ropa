package com.catalogoropa.ventas;

import java.math.BigDecimal;
import java.time.Instant;

/** Una fila de la lista de ventas. La consulta calcula el total en la base, sin traer los ítems. */
public record VentaResumen(Long id, Instant fecha, String compradorNombre, String compradorTelefono,
        CanalVenta canal, EstadoVenta estado, BigDecimal total) {
}
