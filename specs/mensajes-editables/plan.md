# Plan técnico: mensajes de WhatsApp editables

Basado en la [especificación](spec.md).

## Módulos del backend

- `com.catalogoropa.mensajes` (nuevo): la plantilla, su validación y el reemplazo de marcadores. Va en un módulo propio y no dentro de `catalogo` porque, más adelante, también lo va a usar `avisos`. Así ninguno de los dos depende del otro.
- `com.catalogoropa.catalogo`: `MensajeConsulta` deja de tener el texto fijo. Sigue armando la lista de prendas y el total, y le pide el texto a `mensajes`.

### Clases

- `TipoMensaje` (enum): por ahora, solo `CONSULTA_COMPRA`. Cada valor conoce su **texto original**, sus marcadores válidos y los obligatorios.
- `PlantillaMensaje` (entidad): `tipo` y `texto`. Solo existe una fila cuando el administrador modificó el texto.
- `PlantillasDeMensaje` (servicio):
  - `texto(tipo)`: devuelve el guardado o, si no hay, el original.
  - `guardar(tipo, texto)`: valida y guarda.
  - `restaurar(tipo)`: borra la fila.
  - `completar(texto, valores)`: reemplaza los marcadores.
- `MensajeController`: los endpoints del panel.

### Por qué el texto original vive en el código y no en la base

La alternativa era que la migración insertara el texto original. Pero entonces «restaurar» necesitaría conocerlo también en Java, y el mismo texto quedaría en dos lugares. Con la fila solo para los textos modificados, el original está en `TipoMensaje` y restaurar es borrar la fila.

### Reemplazo de marcadores en una sola pasada

`completar` busca `\{(\w+)\}` con una expresión regular y reemplaza cada coincidencia en un único recorrido (`Matcher.replaceAll` con una función, usando `Matcher.quoteReplacement`). Si se hiciera un `String.replace` por marcador, un cliente llamado `{total}` vería su nombre convertido en el total, porque el segundo reemplazo procesaría el texto que insertó el primero. Hay una prueba para este caso.

## Base de datos

```sql
-- V10
plantilla_mensaje(tipo varchar(30) PRIMARY KEY CHECK (tipo IN ('CONSULTA_COMPRA')),
                  texto varchar(1000) NOT NULL,
                  actualizada_en timestamptz NOT NULL DEFAULT now())
```

Si dos sesiones guardan al mismo tiempo, queda el último texto guardado. Con un único administrador, alcanza.

## API (todas bajo `/api/admin`, con sesión y CSRF)

| Método y ruta | Uso | Respuestas destacadas |
|---|---|---|
| `GET /mensajes/consulta-compra` | `{texto, modificado, marcadores: [{nombre, descripcion, obligatorio}], ejemplo}` | `ejemplo` es el texto vigente con datos de ejemplo |
| `PUT /mensajes/consulta-compra` | `{texto}` | `200` con lo mismo que el `GET`; `400` con el motivo en `campos.texto` |
| `DELETE /mensajes/consulta-compra` | Vuelve al texto original | `200` con lo mismo que el `GET` |

La vista previa la arma el backend con `completar`, para no copiar en JavaScript la lógica de reemplazo y el formato de precios. Se actualiza al guardar, no mientras se escribe.

## Frontend

```
src/funcionalidades/mensajes/
├── mensajesApi.js
└── PantallaMensajes.jsx     texto, marcadores disponibles, vista previa, "Guardar" y "Volver al texto original"
```

Lleva la entrada «Mensajes» en el menú del panel. «Volver al texto original» solo aparece si el texto fue modificado, y pide confirmación en la misma pantalla, sin `window.confirm`.

## Pruebas

- **Unitarias** (`PlantillasDeMensaje`, `MensajeConsulta`):
  - Reemplazo de todos los marcadores, también repetidos, y un nombre `{total}` que no se reinterpreta.
  - Rechazo por falta de obligatorios o por marcadores desconocidos.
  - El texto original produce exactamente el mensaje de `MensajeConsultaTest`.
- **Integración** (MockMvc y Testcontainers):
  - `GET`, `PUT` y `DELETE` con éxito; `400` por validación; `401` sin sesión y `403` sin CSRF.
  - La consulta del carrito usa el texto guardado y, después de restaurar, el original.
- **Frontend** (Vitest): guardar, mostrar un error de validación, restaurar con confirmación.

## Riesgos

- El administrador puede quitar la aclaración de que la disponibilidad se tiene que confirmar. Se actualiza `specs/catalogo-y-carrito/spec.md`: la aclaración pasa a ser parte del texto original, no una regla fija.
- Un texto mal redactado llega a todos los clientes. La vista previa ayuda a detectarlo antes.
