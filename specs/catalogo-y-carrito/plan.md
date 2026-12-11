# Plan técnico: catálogo y carrito

Basado en la [especificación](spec.md).

## Módulos del backend

- `com.catalogoropa.catalogo`: se suman los controladores y consultas públicas (`CatalogoPublicoController`, `CatalogoPublico`) y la consulta por WhatsApp (`ConsultaController`, `ConsultasWhatsapp`, `Telefono`). Se reutilizan las entidades existentes; las respuestas públicas son propias y no exponen el estado de publicación, los requisitos ni otros datos internos.
- `com.catalogoropa.comun`: recibe `LimitadorDeIntentos` y `DemasiadosIntentosException`, que hoy están en `seguridad`, para que el catálogo no dependa del módulo de seguridad. La respuesta `429` pasa de `ManejadorErroresSeguridad` a `ManejadorDeErrores`. El comportamiento del acceso al panel no cambia.

No hay tablas nuevas: la consulta no guarda datos.

## API pública (sin sesión, bajo `/api/catalogo`)

| Método y ruta | Uso | Respuestas destacadas |
|---|---|---|
| `GET /categorias` | Categorías con al menos una prenda publicada | |
| `GET /productos?categoria=&precioMin=&precioMax=&talle=` | Tarjetas: id, nombre, categoría, precio, primera foto y si está sin stock | `400` si un filtro no es válido o `precioMin > precioMax` |
| `GET /productos/{id}` | Detalle: datos, variantes (talle, color, disponible) y fotos por color | `404` si no existe o no está publicada |
| `POST /consultas` | Verifica el carrito y devuelve el enlace de WhatsApp | `409` con los problemas por variante, `429` por límite, `503` si falta configurar el número |

- **Filtros:** se combinan. `talle` muestra las prendas con al menos una variante de ese talle con stock. Los precios son inclusivos.
- **Stock privado:** la API pública nunca informa cantidades, solo si una variante está disponible (stock mayor que cero). El carrito admite hasta 10 unidades por variante; la consulta comprueba si alcanzan.
- **Solicitud de consulta:** `{nombre, telefono, items: [{varianteId, cantidad, precioMostrado}]}`. Nombre de 1 a 60 caracteres; de 1 a 30 ítems; cantidades entre 1 y 10; sin variantes repetidas (el carrito ya las agrupa).
- **Respuesta `200`:** `{urlWhatsapp}`, con el mensaje en el parámetro `text` de `https://wa.me/<número>`.
- **Respuesta `409`:** un ProblemDetail con `problemas`: `[{varianteId, tipo, mensaje, precioActual}]`. Los tipos son `NO_DISPONIBLE` (no existe o no está publicada), `SIN_STOCK` (las unidades pedidas no alcanzan; no se informa cuántas hay) y `PRECIO_CAMBIADO` (informa el precio vigente). Se informan todos los problemas a la vez.
- **Número del negocio:** propiedad `app.whatsapp.numero` (`APP_WHATSAPP_NUMERO`), solo dígitos con código de país. Si no está configurado, el backend arranca igual y la consulta responde `503` con un mensaje claro; el catálogo sigue funcionando.

## Mensaje

```
Hola, soy Ana (+5491123456789). Quiero consultar por:
- Remera básica, talle M, color Negro: 2 × $ 20.000,00 = $ 40.000,00
Total estimado: $ 40.000,00
Entiendo que la disponibilidad se tiene que confirmar.
```

## Frontend

```
src/funcionalidades/
├── catalogo/   PantallaCatalogo (lista y filtros), PantallaProductoPublico (detalle), catalogoApi
└── carrito/    CarritoContext (estado y sessionStorage), PantallaCarrito, FormularioConsulta, carritoApi
```

- `/` muestra el catálogo y reemplaza a la página provisoria `EstadoServidor`; `/productos/:id`, el detalle; `/carrito`, el carrito. Un encabezado público común muestra el enlace al carrito con la cantidad de unidades.
- Los filtros se reflejan en la URL (`?categoria=1&talle=M`), así se pueden compartir y el botón «atrás» funciona.
- El detalle permite elegir color (cambia las fotos) y talle; los talles sin stock se ven deshabilitados con el texto «sin stock», no solo con color.
- El carrito guarda lo necesario para mostrarse sin consultar al servidor: variante, prenda, talle, color, precio, cantidad y foto.
- Ante un `409`, el carrito marca cada ítem con su problema, actualiza los precios cambiados y ofrece quitar o ajustar los ítems. Ante un `200`, abre el enlace (`window.location`, para que funcione en celulares).

## Pruebas

- **Unitarias:** `Telefono` (formatos válidos e inválidos, `15`, prefijos) y el armado del mensaje.
- **Integración:** los filtros y su combinación, que no aparezcan borradores ni despublicadas, el `404`, cada problema de la consulta, el `200` con el enlace, el `429` y el `503`.
- **Frontend (Vitest):** filtros, selección de variante, límites del carrito, `sessionStorage` y el manejo de los problemas de la consulta.

## Riesgos

- El límite por IP se reinicia si se reinicia el backend y puede afectar a varias personas detrás de una misma conexión (por ejemplo, una red pública). Con 10 intentos cada 15 minutos el riesgo es bajo.
- Detrás de un proxy, la IP visible es la del proxy. Al desplegar habrá que configurar la lectura de la IP real (etapa 7). Ya ocurre lo mismo con el acceso al panel.
- La verificación no reserva stock: el stock puede cambiar después de abrir WhatsApp.
- Como no se informa el stock, un cliente que pide más unidades de las que hay tiene que probar con menos, y cada intento cuenta para el límite.
