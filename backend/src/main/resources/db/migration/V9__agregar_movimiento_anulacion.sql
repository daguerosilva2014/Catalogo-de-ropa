-- La reposición de stock al anular una venta se registra con su propio tipo de movimiento.
ALTER TABLE movimiento_stock DROP CONSTRAINT movimiento_stock_tipo_check;
ALTER TABLE movimiento_stock ADD CONSTRAINT movimiento_stock_tipo_check
    CHECK (tipo IN ('CARGA_INICIAL', 'INGRESO', 'AJUSTE', 'VENTA', 'DEVOLUCION', 'ANULACION'));
