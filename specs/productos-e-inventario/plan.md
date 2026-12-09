# Plan técnico: productos e inventario

Basado en la [especificación](spec.md).

## Módulos del backend

Siguiendo `docs/04 - Arquitectura.md`, sección 7:

- `com.catalogoropa.catalogo`: categorías, prendas (`Producto`), variantes, fotos y publicación.
- `com.catalogoropa.inventario`: ingresos, ajustes, movimientos y el bloqueo del stock.
- `com.catalogoropa.comun`: `ManejadorDeErrores` (validaciones en español con `campos`: el mensaje de cada campo inválido; `404` y `409` se agregan con la primera funcionalidad que los usa). Los mensajes de Bean Validation están en `ValidationMessages.properties`.

El stock es una columna de `variante`, pero solo lo modifica `inventario`, mediante `OperacionesDeStock`. Por eso los dos módulos dependen entre sí: `inventario` usa la entidad `Variante` y `catalogo` usa `OperacionesDeStock` para registrar la carga inicial al crear una variante (dentro de la misma transacción, `Propagation.MANDATORY`). La alternativa, mover el alta de variantes a `inventario`, repartiría las variantes en dos módulos. Esa clase bloquea la variante, valida, actualiza el stock y registra el movimiento en la misma transacción. Las ventas y devoluciones (etapa 5) la reutilizarán.

## Base de datos

Una migración por tarea:

```sql
-- V3
categoria(id bigserial PK, nombre varchar(50) NOT NULL)             -- índice único sobre lower(nombre)
-- V4
producto(id bigserial PK, nombre varchar(120) NOT NULL, descripcion varchar(2000),
         categoria_id bigint REFERENCES categoria(id),            -- sin cascada: la categoría con prendas no se borra
         precio numeric(12,2) CHECK (precio > 0),
         estado varchar(12) NOT NULL CHECK (estado IN ('BORRADOR','PUBLICADO','DESPUBLICADO')),
         creado_en timestamptz, actualizado_en timestamptz)
-- V5
variante(id bigserial PK, producto_id bigint NOT NULL REFERENCES producto(id),
         talle varchar(3) NOT NULL CHECK (talle IN ('S','M','L','XL','XXL')),
         color varchar(30) NOT NULL, stock integer NOT NULL CHECK (stock >= 0))
                                                                  -- índice único (producto_id, talle, lower(color))
movimiento_stock(id bigserial PK, variante_id bigint NOT NULL REFERENCES variante(id),
         tipo varchar(15) NOT NULL CHECK (tipo IN ('CARGA_INICIAL','INGRESO','AJUSTE','VENTA','DEVOLUCION')),
         cambio integer NOT NULL, stock_resultante integer NOT NULL CHECK (stock_resultante >= 0),
         motivo varchar(200), creado_en timestamptz NOT NULL)
-- V6
foto(id bigserial PK, producto_id bigint NOT NULL REFERENCES producto(id), color varchar(30) NOT NULL,
     clave varchar(100) NOT NULL UNIQUE, tipo_contenido varchar(20) NOT NULL, creado_en timestamptz NOT NULL)
```

`CHECK (stock >= 0)` es la última protección. La regla principal se valida en Java para dar un mensaje claro.

## API (todas bajo `/api/admin`, con sesión y CSRF)

| Método y ruta | Uso | Respuestas destacadas |
|---|---|---|
| `GET/POST /categorias`, `PUT/DELETE /categorias/{id}` | Administrar categorías | `409` si el nombre está repetido o la categoría tiene prendas |
| `GET /productos`, `POST /productos` | Listar o crear (en borrador) | `201` |
| `GET/PUT /productos/{id}` | Ver detalle (con variantes y fotos por color) o modificar | `409` si deja incompleta una prenda publicada |
| `POST /productos/{id}/publicar`, `/despublicar` | Cambiar el estado | `422` con la lista de requisitos que faltan |
| `POST /productos/{id}/variantes`, `DELETE /variantes/{id}` | Crear con stock inicial o eliminar | `409` si hay duplicado o movimientos |
| `POST /productos/{id}/colores/renombrar` | `{actual, nuevo}` | `409` si genera duplicados |
| `POST /variantes/{id}/ingresos`, `/ajustes` | Operaciones de stock | `409` si el ajuste no cambia nada (los datos son válidos, pero chocan con el stock actual) |
| `GET /productos/{id}/movimientos?pagina=` | Historial, del más reciente al más antiguo, de a 50 | |
| `POST /productos/{id}/fotos` (multipart: `color`, `archivo`), `DELETE /fotos/{id}` | Fotos | `413` si pesa más de 5 MB, `415` si el tipo no es válido |

Las imágenes en desarrollo se sirven públicamente desde `GET /imagenes/{clave}`.

## Fotos

`AlmacenamientoImagenes` es una interfaz con dos métodos, `guardar` y `eliminar`. Esta vez la interfaz se justifica porque va a haber dos implementaciones según el entorno: `AlmacenamientoLocal` (una carpeta configurable con `APP_IMAGENES_DIRECTORIO`) y, en la etapa de despliegue, R2. La clave de cada archivo es aleatoria (UUID más la extensión del tipo real), así nunca se usa el nombre que envía el usuario. El tipo se detecta por los primeros bytes del archivo (la "firma" de JPEG, PNG o WebP), sin dependencias nuevas.

## Frontend

```
src/
├── estilos.css                      estilos globales simples con variables CSS (sin dependencias)
├── panel/DisenioPanel.jsx           encabezado, menú del panel y cierre de sesión
└── funcionalidades/
    ├── categorias/                  PantallaCategorias
    ├── productos/                   PantallaProductos, PantallaProducto (datos, variantes, fotos, publicación)
    └── inventario/                  ingreso, ajuste e historial (dentro de PantallaProducto)
```

## Pruebas

- **Unitarias:** las reglas de publicación (qué falta), la detección del tipo de imagen y las validaciones de stock.
- **Integración** (MockMvc y Testcontainers): cada endpoint con sus casos de éxito y error, `401` sin sesión, el historial y las reglas de eliminación.
- **Concurrencia:** dos hilos ajustan e ingresan sobre la misma variante a la vez. Al final, el stock y el historial deben ser coherentes y nunca negativos.
- **Frontend** (Vitest): los formularios y la presentación de los errores del backend.

## Publicación

`RequisitosPublicacion` es la única definición de lo que necesita una prenda para publicarse. Se usa en tres lugares: al publicar (`422` con la lista `errores`), en el detalle de la prenda (`requisitosFaltantes`, para avisar antes de intentar publicar) y para proteger las prendas publicadas.

Las operaciones que pueden dejar incompleta una prenda publicada (modificar sus datos, agregar o eliminar una variante, eliminar una foto) siguen los mismos pasos dentro de su transacción: bloquean la fila de la prenda (`SELECT ... FOR UPDATE`), aplican el cambio y vuelven a calcular los requisitos. Si falta algo, responden `409` y la transacción deshace el cambio. Se descartó controlar cada caso por separado porque repetiría la regla en varios lugares. El bloqueo evita que una publicación se cruce con, por ejemplo, la eliminación de la última foto de un color (`ConcurrenciaPublicacionTest`). Renombrar un color y cargar fotos no necesitan el control: no pueden dejar incompleta una prenda.

## Riesgos

- El bloqueo pesimista hace esperar a las operaciones simultáneas sobre una misma variante. Con un solo administrador y ventas manuales, la espera es mínima.
- Los archivos sin uso, cuando falla su borrado, solo quedan registrados en los logs. No hay una limpieza automática.
- Las fotos locales no sirven en producción si el servidor no tiene un disco persistente. Por eso R2 es necesario en el despliegue.
