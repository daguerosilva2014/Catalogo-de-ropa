# ADR 0003: Control de concurrencia del stock con bloqueo pesimista

- **Estado:** aceptada
- **Fecha:** 2026-12-04

## Contexto

El stock de una variante cambia por cargas iniciales, ingresos, ajustes y, más adelante, ventas y devoluciones. Si dos operaciones leen el mismo stock al mismo tiempo y cada una guarda su resultado, una pisa a la otra (*actualización perdida*). Por ejemplo, dos ingresos de 1 unidad sobre un stock de 0 dejarían 1 en lugar de 2. En las ventas, ese mismo problema permitiría vender más unidades que las disponibles. Además, cada movimiento registra el stock resultante, así que cada operación tiene que conocer el stock exacto con el que trabaja.

## Decisión

Cada operación sobre el stock de una variante existente la lee con **bloqueo pesimista** (`@Lock(PESSIMISTIC_WRITE)`, que en PostgreSQL es `SELECT ... FOR UPDATE`) dentro de su transacción. Una segunda operación sobre la misma variante espera hasta que la primera confirme, y después lee el stock ya actualizado. Todas las operaciones pasan por `OperacionesDeStock` (módulo `inventario`), que actualiza la variante y registra el movimiento en la misma transacción.

Como última protección, la base tiene `CHECK (stock >= 0)` en `variante` y en `movimiento_stock.stock_resultante`.

Cuando una operación afecte a varias variantes (una venta con varios ítems), las bloqueará en orden ascendente de id. Si dos ventas bloquearan las mismas variantes en distinto orden, cada una podría quedar esperando a la otra (*deadlock*).

## Alternativas consideradas

- **Bloqueo optimista (`@Version`):** no espera, pero la segunda operación falla y hay que reintentarla o mostrar un error. Con un único administrador y ventas manuales, la espera es mínima, y reintentar agrega complejidad.
- **UPDATE condicional (`UPDATE ... SET stock = stock - n WHERE stock >= n`):** es atómico y eficiente, pero deja la regla en SQL y complica registrar el stock resultante de cada movimiento.

## Consecuencias

- Las operaciones simultáneas sobre la misma variante se ejecutan una después de la otra. Las de variantes distintas no se bloquean entre sí.
- `ConcurrenciaStockTest` lanza operaciones realmente simultáneas en varios hilos y comprueba que no se pierdan actualizaciones. Sin el bloqueo, esa prueba falla.
- Las transacciones que bloquean deben ser cortas. No se debe, por ejemplo, enviar un correo o subir un archivo mientras se mantiene el bloqueo.

## Ampliación (2026-12-14): devoluciones y anulaciones

Una devolución o una anulación valida contra lo ya devuelto de la venta, no solo contra el stock. Dos operaciones simultáneas sobre la misma venta (por ejemplo, un doble envío o dos pestañas del panel) podrían leer las mismas cantidades devueltas y superar entre ambas las unidades vendidas. Por eso estas operaciones bloquean primero la fila de la venta (`SELECT ... FOR UPDATE`) y después sus variantes, en orden ascendente de id. Confirmar una venta solo bloquea variantes, así que el orden venta → variantes no genera esperas circulares.
