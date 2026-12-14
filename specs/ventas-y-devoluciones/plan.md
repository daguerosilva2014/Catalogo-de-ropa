# Plan técnico: ventas y devoluciones

Basado en la [especificación](spec.md).

## Módulos del backend

- `com.catalogoropa.ventas` (nuevo): ventas, devoluciones y anulaciones.
- `com.catalogoropa.inventario`: `OperacionesDeStock` suma las operaciones que usan las ventas. Sigue siendo el único punto que modifica el stock y registra movimientos.
- `com.catalogoropa.comun`: recibe `Telefono` y `TelefonoArgentino` desde `catalogo`, porque ahora los usan el carrito y las ventas.

### Operaciones nuevas de `OperacionesDeStock`

Todas con `Propagation.MANDATORY`: se ejecutan dentro de la transacción de la venta, la devolución o la anulación, así el registro y los cambios de stock se confirman o se deshacen juntos.

- `bloquearEnOrden(ids)`: bloquea las variantes en orden ascendente de id (ADR 0003) y las devuelve.
- `descontarPorVenta(variante, cantidad, motivo)` y `reponer(variante, cantidad, tipo, motivo)`: cambian el stock de una variante ya bloqueada y registran el movimiento (`VENTA`, `DEVOLUCION` o `ANULACION`).

El motivo del movimiento identifica la operación, por ejemplo «Venta n.º 12» o «Devolución de la venta n.º 12: no le quedó bien». Así el historial de stock se puede relacionar con la venta sin agregar una clave foránea de `movimiento_stock` hacia `ventas`, lo que acoplaría el inventario a otro módulo.

### Confirmar una venta (`Ventas.confirmar`)

En una transacción:

1. Rechaza variantes repetidas (`400`).
2. Bloquea las variantes en orden de id. Si alguna no existe, `404`.
3. Comprueba todas: stock suficiente y prenda con precio (una prenda en borrador puede no tenerlo). Si alguna falla, `409` con la lista `errores` (una entrada por variante) y no descuenta nada.
4. Guarda la venta con los datos históricos de cada ítem (nombre de la prenda, talle, color, precio unitario y subtotal) y descuenta el stock.

El total no se guarda: se calcula sumando los subtotales guardados, que ya no cambian.

### Devolución y anulación

Bloquean primero la venta (`SELECT ... FOR UPDATE`) y después las variantes (ampliación del ADR 0003). Con la venta bloqueada, calculan lo ya devuelto de cada ítem y validan:

- Devolución: venta no anulada; cada ítem pertenece a la venta; `cantidad <= vendida - devuelta`. Si falla, `409`.
- Anulación: venta no anulada; cada cantidad a reponer `<= vendida - devuelta` (puede ser 0). Los ítems omitidos se reponen con 0. Marca la venta como `ANULADA` con su fecha.

## Base de datos

```sql
-- V7
venta(id bigserial PK, comprador_nombre varchar(120) NOT NULL, comprador_telefono varchar(20) NOT NULL,
      canal varchar(12) NOT NULL CHECK (canal IN ('WHATSAPP','INSTAGRAM','PRESENCIAL','OTRO')),
      estado varchar(10) NOT NULL CHECK (estado IN ('CONFIRMADA','ANULADA')),
      creada_en timestamptz NOT NULL, anulada_en timestamptz)
item_venta(id bigserial PK, venta_id bigint NOT NULL REFERENCES venta(id),
      variante_id bigint NOT NULL REFERENCES variante(id),          -- sin cascada; la variante ya no se puede eliminar
      nombre_prenda varchar(120) NOT NULL, talle varchar(3) NOT NULL, color varchar(30) NOT NULL,
      cantidad integer NOT NULL CHECK (cantidad > 0),
      precio_unitario numeric(12,2) NOT NULL, subtotal numeric(12,2) NOT NULL,
      UNIQUE (venta_id, variante_id))
-- V8
devolucion(id bigserial PK, venta_id bigint NOT NULL REFERENCES venta(id), motivo varchar(200),
      creada_en timestamptz NOT NULL)
item_devolucion(id bigserial PK, devolucion_id bigint NOT NULL REFERENCES devolucion(id),
      item_venta_id bigint NOT NULL REFERENCES item_venta(id), cantidad integer NOT NULL CHECK (cantidad > 0))
-- V9: agrega 'ANULACION' al CHECK de movimiento_stock.tipo
```

`UNIQUE (venta_id, variante_id)` es la última protección contra variantes repetidas. La regla principal se valida en Java para dar un mensaje claro. La búsqueda por nombre o teléfono usa `ILIKE` sin índice especial: con el volumen de un emprendimiento no hace falta.

## API (todas bajo `/api/admin`, con sesión y CSRF)

| Método y ruta | Uso | Respuestas destacadas |
|---|---|---|
| `POST /ventas` | `{compradorNombre, compradorTelefono, canal, items: [{varianteId, cantidad}]}` | `201` con el detalle; `400` por validación o variante repetida; `404` si una variante no existe; `409` con `errores` si falta stock o precio |
| `GET /ventas?buscar=&pagina=` | Lista de la más reciente a la más antigua, de a 50; `buscar` filtra por nombre o teléfono | |
| `GET /ventas/{id}` | Detalle: ítems con vendida, devuelta y disponible para devolver; devoluciones; estado y total | `404` |
| `POST /ventas/{id}/devoluciones` | `{motivo, items: [{itemVentaId, cantidad}]}` | `201`; `409` si supera lo disponible o la venta está anulada |
| `POST /ventas/{id}/anulacion` | `{items: [{itemVentaId, cantidadAReponer}]}` | `200` con el detalle; `409` si ya está anulada o supera lo disponible |

## Frontend

```
src/funcionalidades/ventas/
├── ventasApi.js
├── PantallaVentas.jsx          lista con búsqueda y paginación
├── PantallaNuevaVenta.jsx      comprador, canal e ítems; resumen con total y "Confirmar venta"
├── SelectorVariante.jsx        elige prenda y luego talle y color (usa GET /productos y GET /productos/{id})
├── PantallaVenta.jsx           detalle, estado e historial de devoluciones
├── FormularioDevolucion.jsx
└── FormularioAnulacion.jsx
```

El selector reutiliza los endpoints de productos que ya existen, sin crear una búsqueda nueva de variantes. Los botones de confirmar se deshabilitan mientras se envía la solicitud; es una mejora de uso, la protección real está en el backend. El historial de movimientos de inventario muestra el tipo nuevo, `ANULACION`.

## Pruebas

- **Unitarias:** el cálculo de subtotales y total, y el disponible para devolver de cada ítem.
- **Integración** (MockMvc y Testcontainers): cada endpoint con éxito y error; venta sin stock suficiente que no descuenta nada; datos históricos que no cambian al modificar la prenda; devoluciones parciales hasta el límite; anulación con y sin devoluciones previas; movimientos generados; `401` sin sesión.
- **Concurrencia:** dos ventas simultáneas de la última unidad (se confirma una sola) y dos devoluciones simultáneas de la misma unidad (se acepta una sola). Sin los bloqueos, estas pruebas fallan.
- **Frontend** (Vitest): formulario de venta (líneas, total, errores de stock), devolución y anulación.

## Riesgos

- El total registrado puede diferir del cobrado si se acordó un descuento por fuera; es una decisión de la spec, no un error.
- Mover `Telefono` a `comun` cambia archivos del carrito que todavía no están commiteados. Conviene commitear el trabajo del carrito antes de empezar.
- No hay reportes ni totales por período: quedan fuera del alcance.
