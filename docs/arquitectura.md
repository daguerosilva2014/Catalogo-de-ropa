# Arquitectura

El sistema es un monolito Spring Boot con una API REST, un frontend React y PostgreSQL. Los motivos de cada decisión están en los [ADR](adr/README.md).

## Módulos del backend

Cada paquete de `com.catalogoropa` agrupa una funcionalidad completa:

| Módulo | Responsabilidad |
|---|---|
| `catalogo` | Prendas, categorías, variantes, fotos, publicación, catálogo público y consulta por WhatsApp |
| `inventario` | Cambios de stock e historial de movimientos |
| `ventas` | Ventas, devoluciones y anulaciones |
| `mensajes` | Texto editable del mensaje de WhatsApp |
| `seguridad` | Acceso del administrador, sesión y recuperación de contraseña |
| `comun` | Errores de la API, límite de intentos y validación de teléfonos |

Todos los cambios de stock de una variante existente pasan por `OperacionesDeStock`. Las operaciones que usan las ventas exigen una transacción abierta, así que la venta y su descuento se confirman o se deshacen juntos.

## Frontend

React está organizado con el mismo criterio, en `src/funcionalidades/`. Hay dos áreas: las páginas públicas y el panel en `/admin`. El carrito se guarda en `sessionStorage`, por lo que sobrevive a una recarga, pero no al cierre de la pestaña.

## Modelo de datos

```mermaid
erDiagram
    categoria ||--o{ producto : agrupa
    producto ||--o{ variante : tiene
    producto ||--o{ foto : muestra
    variante ||--o{ movimiento_stock : registra
    venta ||--|{ item_venta : contiene
    variante ||--o{ item_venta : "se vende en"
    venta ||--o{ devolucion : recibe
    devolucion ||--|{ item_devolucion : contiene
    item_venta ||--o{ item_devolucion : "se devuelve en"
    administrador ||--o{ token_recuperacion : solicita
```

- **Variante:** combina talle y color, y tiene su propio stock. El precio es común a toda la prenda.
- **Venta:** cada ítem copia el nombre, el talle, el color y el precio. Cambiar el catálogo no altera las ventas anteriores.
- **Movimiento:** cada cambio de stock guarda la diferencia, el stock resultante y su motivo.

Flyway crea y versiona el esquema. Hibernate solo comprueba que coincida con las entidades.

## Reglas principales

| Operación | Regla |
|---|---|
| Publicar una prenda | Necesita descripción, categoría, precio, al menos una variante y una foto de cada color |
| Consultar por WhatsApp | Verifica stock y precios. No reserva unidades ni guarda los datos del cliente |
| Confirmar una venta | Descuenta todas las prendas o ninguna |
| Registrar una devolución | No puede superar lo vendido menos lo ya devuelto |
| Anular una venta | El administrador elige cuántas unidades vuelven al stock |

## Concurrencia

Las operaciones de stock bloquean la fila de cada variante con `SELECT ... FOR UPDATE`. Si una venta tiene varias, las bloquea por orden de id para evitar bloqueos mutuos. Las devoluciones y anulaciones bloquean antes la venta.

Como última protección, la base rechaza un stock negativo.

## Fotos

La base guarda una referencia, y el archivo va a un almacenamiento detrás de la interfaz `AlmacenamientoImagenes`. Hoy hay una implementación, que usa una carpeta local.

Se aceptan JPEG, PNG y WebP de hasta 5 MB. El tipo se comprueba por el contenido del archivo, no por su extensión, y el nombre se genera al azar.

## Seguridad

- **Sesión:** cookie `HttpOnly` y `SameSite=Lax`, con 8 horas de inactividad. En producción hay que activar `Secure` con `COOKIE_SECURE=true`.
- **CSRF:** las operaciones que modifican datos exigen un token, incluidas las públicas.
- **Contraseñas:** se guardan con BCrypt. Cambiarla cierra las sesiones abiertas.
- **Recuperación:** el enlace vence a los 30 minutos y sirve una sola vez. La respuesta no revela si la cuenta existe.
- **Límite de intentos:** se aplica al login, a la recuperación y a las consultas por WhatsApp.
