# ADR 0005: Bloqueo de la venta en devoluciones y anulaciones

- **Estado:** aceptada
- **Fecha:** 2026-12-14
- **Complementa:** ADR 0003

## Contexto

El ADR 0003 protege el stock: cada operación bloquea las variantes que modifica. Pero una devolución o una anulación no valida solo contra el stock, sino contra lo ya devuelto de la venta: no se puede devolver ni reponer más de lo vendido menos lo devuelto. Dos operaciones simultáneas sobre la misma venta (por ejemplo, un doble envío desde el panel, dos pestañas abiertas o una devolución y una anulación a la vez) podrían leer las mismas cantidades devueltas antes de que la otra confirme, pasar ambas la validación y reponer entre las dos más unidades de las vendidas. Bloquear solo las variantes no alcanza, porque la lectura de lo devuelto ocurre antes.

Aunque el panel tiene un único administrador, estos casos no dependen de que haya dos personas.

## Decisión

Las devoluciones y anulaciones bloquean primero la fila de la venta (`SELECT ... FOR UPDATE`, `VentaRepository.findByIdParaActualizar`) y recién después leen sus devoluciones, validan y bloquean las variantes en orden ascendente de id (ADR 0003). Ambas operaciones obtienen ese bloqueo desde un único método, `Ventas.bloquearConDevoluciones`, que exige una transacción abierta (`Propagation.MANDATORY`).

Confirmar una venta solo bloquea variantes, así que el orden venta → variantes no genera esperas circulares.

## Alternativas consideradas

- **No bloquear la venta y proteger solo desde el frontend** (deshabilitar el botón mientras se envía): no cubre dos pestañas ni reintentos de red, y el backend no puede confiar en el cliente.
- **Validar después de bloquear las variantes:** funcionaría para devoluciones que comparten variantes, pero una anulación que no repone unidades no bloquea ninguna variante y podría cruzarse con una devolución.
- **Restricción en la base** (por ejemplo, un trigger que sume lo devuelto): deja la regla en SQL y complica el mensaje de error.

## Consecuencias

- Dos operaciones sobre la misma venta se ejecutan una después de la otra; la segunda ve lo que registró la primera.
- `ConcurrenciaVentaTest` lanza devoluciones y anulaciones simultáneas sobre una venta. Sin el bloqueo, se aceptaron 8 devoluciones de una única unidad vendida y, en la prueba mixta, el stock terminó en 10 en lugar de 3.
