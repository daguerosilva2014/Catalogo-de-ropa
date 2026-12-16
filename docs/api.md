# API REST

Las rutas de `/api/admin` requieren la sesión del administrador. Las de `/api/catalogo` y `/api/acceso` son públicas.

**Sesión y CSRF:** la sesión viaja en una cookie. Toda operación que modifica datos necesita el header `X-XSRF-TOKEN`, con el valor de la cookie `XSRF-TOKEN`. Esa cookie se obtiene con `GET /api/acceso/sesion`.

## Catálogo público

| Método y ruta | Uso |
|---|---|
| `GET /api/catalogo/categorias` | Categorías |
| `GET /api/catalogo/productos` | Prendas publicadas. Filtros: `categoria`, `precioMin`, `precioMax`, `talle` |
| `GET /api/catalogo/productos/{id}` | Detalle con fotos y disponibilidad por variante |
| `POST /api/catalogo/consultas` | Verifica el carrito y devuelve el enlace de WhatsApp |

## Acceso

| Método y ruta | Uso |
|---|---|
| `POST /api/acceso/login` | Inicia sesión |
| `GET /api/acceso/sesion` | Administrador actual; 401 si no hay sesión |
| `POST /api/acceso/logout` | Cierra la sesión |
| `POST /api/acceso/recuperacion` | Pide un enlace de recuperación. Siempre responde 202 |
| `POST /api/acceso/recuperacion/confirmar` | Cambia la contraseña con el enlace |

## Prendas

| Método y ruta | Uso |
|---|---|
| `GET /api/admin/categorias` | Lista las categorías |
| `POST /api/admin/categorias` | Crea una categoría |
| `PUT /api/admin/categorias/{id}` | Edita una categoría |
| `DELETE /api/admin/categorias/{id}` | Borra una categoría sin prendas |
| `GET /api/admin/productos` | Lista las prendas |
| `POST /api/admin/productos` | Crea una prenda como borrador |
| `GET /api/admin/productos/{id}` | Detalle, con lo que falta para publicarla |
| `PUT /api/admin/productos/{id}` | Edita una prenda |
| `POST /api/admin/productos/{id}/publicar` | Publica la prenda |
| `POST /api/admin/productos/{id}/despublicar` | La retira del catálogo |
| `POST /api/admin/productos/{id}/variantes` | Agrega un talle y color, con stock inicial |
| `DELETE /api/admin/variantes/{id}` | Borra una variante |
| `POST /api/admin/productos/{id}/colores/renombrar` | Cambia el nombre de un color |
| `POST /api/admin/productos/{id}/fotos` | Sube una foto (`multipart/form-data`: `color`, `archivo`) |
| `DELETE /api/admin/fotos/{id}` | Borra una foto |

## Stock

| Método y ruta | Uso |
|---|---|
| `POST /api/admin/variantes/{id}/ingresos` | Suma unidades |
| `POST /api/admin/variantes/{id}/ajustes` | Corrige la cantidad, con un motivo |
| `GET /api/admin/productos/{id}/movimientos` | Historial paginado con `pagina`, desde 0 |

## Ventas

| Método y ruta | Uso |
|---|---|
| `GET /api/admin/ventas` | Lista paginada. `buscar` filtra por nombre o teléfono del comprador |
| `POST /api/admin/ventas` | Confirma una venta y descuenta el stock |
| `GET /api/admin/ventas/{id}` | Detalle con sus devoluciones |
| `POST /api/admin/ventas/{id}/devoluciones` | Registra una devolución total o parcial |
| `POST /api/admin/ventas/{id}/anulacion` | Anula la venta, con las unidades a reponer |

## Mensaje de WhatsApp

| Método y ruta | Uso |
|---|---|
| `GET /api/admin/mensajes/consulta-compra` | Texto actual |
| `PUT /api/admin/mensajes/consulta-compra` | Cambia el texto |
| `DELETE /api/admin/mensajes/consulta-compra` | Restaura el original |

## Estado

| Método y ruta | Uso |
|---|---|
| `GET /api/estado` | Comprueba que el backend responde. No comprueba la base de datos |

## Errores

Los errores con detalle siguen RFC 9457 (*Problem Details*). `detail` contiene el mensaje para la persona, y algunos agregan información:

| Propiedad | Contenido |
|---|---|
| `campos` | Mensaje de cada campo inválido |
| `errores` | Lista de problemas, como las prendas sin stock suficiente |
| `problemas` | Prendas del carrito que cambiaron de precio o disponibilidad |

| Código | Significado |
|---|---|
| 400 | Datos o enlace de recuperación inválidos |
| 401 | Credenciales incorrectas o falta iniciar sesión |
| 403 | Falta el token CSRF o es inválido |
| 404 | El recurso no existe |
| 409 | Conflicto: falta stock, cambió el carrito o el dato está duplicado |
| 413 | La foto supera los 5 MB |
| 415 | El archivo no es una imagen admitida |
| 422 | La prenda no está lista para publicarse, o la contraseña no cumple los requisitos |
| 429 | Demasiados intentos; `Retry-After` indica cuánto esperar |
| 503 | El número de WhatsApp no está configurado |
