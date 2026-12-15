# Plan técnico: avisos de reposición

Basado en la [especificación](spec.md).

## Módulos del backend

- `com.catalogoropa.avisos` (nuevo): solicitudes de aviso, su gestión y el mensaje de WhatsApp.
- `com.catalogoropa.catalogo`: `Variantes.eliminar` informa con un `409` claro cuando la variante tiene solicitudes.
- `com.catalogoropa.comun`: se reutilizan `Telefono`, `TelefonoArgentino` y `LimitadorDeIntentos` sin cambios.

### Dependencia entre módulos

`avisos` depende de `catalogo`, porque una solicitud referencia una `Variante`. Si `Variantes.eliminar` consultara el módulo de avisos, `catalogo` también dependería de `avisos` y quedaría un ciclo. Para evitarlo, la protección la da la clave foránea `solicitud_aviso.variante_id` sin `ON DELETE`: al eliminar, la base rechaza el borrado y `Variantes` traduce ese error en «tiene personas esperando un aviso de reposición». Las solicitudes ya avisadas también impiden el borrado, y está bien: una variante con avisos ya tuvo stock, así que también tiene movimientos.

### Registrar una solicitud (`SolicitudesDeAviso.registrar`)

1. Aplica el límite por IP (10 cada 15 minutos, contando todos los intentos). Si lo supera, `429`.
2. Busca la variante. Si no existe o su prenda no está publicada, `404`, igual que el catálogo público.
3. Si la variante tiene stock, `409`: «Este talle ya tiene stock. Podés agregarlo al carrito».
4. Si ya hay una solicitud pendiente para ese número y variante, `409`: «Ya estás anotado para esta prenda. Te vamos a avisar cuando vuelva».
5. Guarda la solicitud pendiente.

No se bloquea la variante: si entra stock justo mientras alguien se anota, queda una solicitud de más, que no reserva nada y el administrador puede marcar como avisada. Dos solicitudes simultáneas del mismo número las frena el índice único: la segunda recibe el mismo `409` del paso 4.

### Marcar como avisada

Es idempotente: marcar una solicitud ya avisada no cambia nada y responde `204`, para que un doble clic o dos pestañas no muestren un error. Guarda `avisada_en`.

### Mensaje

`MensajeAviso` arma el texto fijo de la especificación y el enlace `https://wa.me/<número del cliente sin +>?text=<mensaje>`. Lo arma el backend, como la consulta del carrito, para que después [mensajes editables](../mensajes-editables/spec.md) solo cambie de dónde sale el texto.

## Base de datos

```sql
-- V10
solicitud_aviso(id bigserial PK,
      variante_id bigint NOT NULL REFERENCES variante(id),   -- sin ON DELETE: impide eliminar la variante
      nombre varchar(60) NOT NULL,
      telefono varchar(20) NOT NULL,                          -- normalizado: +549 y 10 dígitos
      estado varchar(10) NOT NULL CHECK (estado IN ('PENDIENTE','AVISADA')),
      creada_en timestamptz NOT NULL DEFAULT now(),
      avisada_en timestamptz)
CREATE UNIQUE INDEX solicitud_aviso_pendiente_unica ON solicitud_aviso (variante_id, telefono) WHERE estado = 'PENDIENTE';
```

El índice es **parcial**: solo considera las filas pendientes. Así impide dos pendientes del mismo número y variante, pero permite una nueva después de que la anterior se marcó como avisada (RF-46).

## API

| Método y ruta | Acceso | Uso | Respuestas destacadas |
|---|---|---|---|
| `POST /api/catalogo/avisos` | Público, con CSRF y límite por IP | `{varianteId, nombre, telefono, acepta}` | `201`; `400` por validación; `404` si la variante no existe o la prenda no está publicada; `409` si tiene stock o ya está anotado; `429` |
| `GET /api/admin/avisos` | Sesión | Solicitudes pendientes agrupadas por variante | Ver abajo |
| `POST /api/admin/avisos/{id}/avisada` | Sesión y CSRF | Marca la solicitud como avisada | `204`; `404` |

`GET /api/admin/avisos` devuelve una lista de grupos `{varianteId, productoId, prenda, talle, color, stock, publicada, solicitudes: [{id, nombre, telefono, creadaEn, urlWhatsapp}]}`. Primero van los grupos con stock (los que hay que atender) y después los agotados, ordenados por su solicitud más antigua; dentro de cada grupo, las solicitudes van de la más antigua a la más reciente. No se pagina: con el volumen del emprendimiento, las pendientes son pocas.

## Frontend

```
src/funcionalidades/avisos/
├── avisosApi.js
├── FormularioAviso.jsx      público: talle agotado, nombre, teléfono y aceptación
└── PantallaAvisos.jsx       panel: grupos por variante, "Abrir WhatsApp" y "Marcar como avisada"
```

- **Ficha pública:** los talles agotados siguen deshabilitados, sin cambiar la selección actual. Si el color elegido tiene alguno agotado, debajo de los talles aparece «¿No está tu talle? Avisame cuando vuelva», que despliega `FormularioAviso` con un selector de los talles agotados de ese color. Al registrarse, muestra la confirmación; si ya estaba anotado, el mensaje del `409`.
- **Panel:** la entrada «Avisos» en el menú. Cada grupo indica el stock actual y, si corresponde, «Prenda no publicada». «Abrir WhatsApp» abre el enlace en una pestaña nueva (en el panel el administrador hace clic directo, sin esperar al servidor, así que no lo bloquea el navegador) y no cambia el estado. «Marcar como avisada» saca la solicitud de la lista.

## Pruebas

- **Unitarias:** el texto y el enlace de `MensajeAviso`, incluidos caracteres especiales en el nombre y el color.
- **Integración** (MockMvc y Testcontainers):
  - Solicitud válida; validaciones (`400`); variante con stock y prenda no publicada (`409` y `404`); pendiente repetida (`409`); nueva solicitud después de avisada (`201`); `429` al superar el límite; `403` sin token CSRF.
  - Listado con el orden acordado, que incluye las de prendas despublicadas; marcar como avisada, también dos veces; `401` sin sesión en las rutas privadas.
  - Eliminar una variante con solicitudes responde `409` y no borra nada.
- **Concurrencia:** dos solicitudes simultáneas del mismo número y variante dejan una sola pendiente. Sin el índice único, esta prueba falla.
- **Frontend** (Vitest): formulario de aviso (validación, confirmación, ya anotado) y pantalla de avisos (orden, marcar como avisada).

## Riesgos

- Responder «ya estás anotado» revela que un número está anotado para esa variante. Lo exige la especificación (RF-42) y el dato expuesto es mínimo, pero conviene saberlo.
- Cualquiera puede anotar un número ajeno: el formato válido no acredita que el número sea de quien lo ingresa. El límite por IP reduce el abuso, y como el aviso es manual, el administrador ve los datos antes de escribir.
- Las solicitudes avisadas se conservan sin plazo. Si más adelante se decide borrarlas después de un tiempo, es un cambio aparte.
