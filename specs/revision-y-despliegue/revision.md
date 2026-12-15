# Revisión previa al despliegue (etapa 7)

**Fecha:** 14/12/2026. **Alcance:** revisión del código y la configuración, sin cambios. No incluye el recorrido manual en el navegador (ver la lista al final).

## Hallazgos

### Prioridad alta: bloquean una demo publicada

| # | Hallazgo | Dónde | Consecuencia | Propuesta |
|---|---|---|---|---|
| A1 | No está definido cómo se sirven React y la API en producción. En desarrollo, el proxy de Vite los une en un solo origen. | `docs/04` sección 15.4, `frontend/vite.config.js` | Sin el mismo origen, la cookie de sesión y el token CSRF no funcionan como se diseñaron (ADR 0001). Además, recargar una ruta de React como `/admin/ventas` daría 404. | Elegir entre: (a) Spring Boot sirve el build de React (un solo servicio, con *fallback* a `index.html`), o (b) un proxy o *rewrites* de la plataforma. |
| A2 | Las fotos se guardan en una carpeta local; R2 no está implementado. | `AlmacenamientoLocal`, ADR 0004 | En planes gratuitos el disco suele ser efímero: las fotos se pierden en cada reinicio o redespliegue. | Implementar `AlmacenamientoR2` (la interfaz `AlmacenamientoImagenes` ya existe para esto). |
| A3 | La configuración de producción tiene **valores por defecto de desarrollo**: `COOKIE_SECURE=false`, credenciales de la base `catalogo/catalogo_local`, `FORWARD_HEADERS_STRATEGY=none` y `APP_URL_PUBLICA=http://localhost:5173`. | `application.properties` | Si falta una variable al desplegar, el backend arranca igual, en silencio, con una configuración insegura o rota: cookie sin `Secure`, límites por IP compartidos por todos los clientes, enlaces de recuperación a localhost. | Un perfil `prod` sin valores por defecto para esas variables, para que el backend **no arranque** si falta alguna. |
| A4 | No hay proveedor de correo de producción. | `docs/04` sección 17 | La recuperación de contraseña no funciona fuera de desarrollo. | Elegir el proveedor (SMTP) al definir el alojamiento. |

### Prioridad media

| # | Hallazgo | Dónde | Propuesta |
|---|---|---|---|
| M1 | ESLint informa 9 errores `react-hooks/set-state-in-effect` y 1 advertencia `exhaustive-deps`. Revisé la advertencia: es intencional y está comentada (`PantallaCatalogo.jsx:34`). Los errores son el mismo patrón en 8 pantallas: reiniciar el estado de carga dentro del efecto que pide los datos. Funciona, pero provoca un render extra. | `npm run lint` | Decidir entre refactorizar ese patrón (por ejemplo, un hook común de carga) o desactivar la regla con una justificación. Hoy el lint no pasa, así que no se puede usar como control. |
| M2 | No hay análisis de vulnerabilidades de las dependencias del backend. El frontend no tiene ninguna (`npm audit --omit=dev`: 0). | `backend/pom.xml` | Activar Dependabot en GitHub o correr OWASP Dependency-Check una vez antes de publicar. |
| M3 | Spring Boot 3.5.16. Hay que verificar si la rama 3.5 todavía recibe parches gratuitos a la fecha de publicar. | `backend/pom.xml` | Consultar el calendario de soporte de Spring; si terminó, planificar la migración a Boot 4 como tarea aparte. |
| M4 | No hay copias de seguridad ni un procedimiento de restauración. | `docs/05` sección 6 | Definirlo con el proveedor de base de datos elegido y probar una restauración. |

### Prioridad baja

| # | Hallazgo | Propuesta |
|---|---|---|
| B1 | No hay `Content-Security-Policy`. Las demás cabeceras de seguridad las agrega Spring Security por defecto. | Definirla junto con A1, porque depende de quién sirve el HTML. |
| B2 | No hay pruebas E2E. | Antes del uso real, al menos una del flujo de venta. |

## Verificado sin problemas

- **CSRF** en toda operación que modifica datos, incluidas las públicas; **cambio del id de sesión** al iniciar sesión; `401` sin sesión en `/api/admin/**` (`ConfiguracionSeguridad.java`).
- **Límites de intentos** en el login, la recuperación y las consultas por WhatsApp.
- **Fotos:** el tipo se detecta por la firma de los bytes, no por la extensión (`TipoImagen.java`); Spring rechaza las rutas con `../` al servirlas; `X-Content-Type-Options: nosniff` viene por defecto.
- **Logs:** los correos se enmascaran y no se registran contraseñas, tokens ni enlaces de recuperación.
- **Errores:** las respuestas usan ProblemDetail con mensajes propios; un error inesperado responde `500` sin detalles internos (Spring Boot no incluye el mensaje por defecto).
- **Frontend:** `lang="es"` y `viewport` para celulares en `index.html`.

## Recorrido manual pendiente (lo hace el usuario)

1. **Acceso:** iniciar sesión, superar el límite de intentos, recuperar la contraseña con Mailpit y cerrar sesión.
2. **Prendas:** crear una prenda con variantes y fotos, publicarla, registrar un ingreso y un ajuste, y ver el historial.
3. **Catálogo:** filtrar, ver el detalle, agregar al carrito, recargar la página y consultar por WhatsApp. Repetirlo con un precio cambiado y con stock insuficiente.
4. **Ventas:** confirmar una venta, intentar vender más de lo disponible, devolver una parte y anular.
5. **Mensajes:** cambiar el texto, consultar desde el carrito, restaurar el original.
6. **Celular:** repetir el paso 3 desde un teléfono en la misma red (`npm run dev -- --host`).
