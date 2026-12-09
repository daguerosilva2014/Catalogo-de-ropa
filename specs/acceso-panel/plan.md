# Plan técnico: acceso al panel

Basado en la [especificación](spec.md) y en los ADR [0001](../../docs/adr/0001-autenticacion-con-spring-security-y-sesion.md) y [0002](../../docs/adr/0002-persistencia-jpa-y-migraciones-flyway.md).

## Dependencias nuevas

Backend (`pom.xml`):

- `spring-boot-starter-security`, `spring-boot-starter-data-jpa` (reemplaza a `-jdbc`), `spring-boot-starter-validation` y `spring-boot-starter-mail`.
- `flyway-core` y `flyway-database-postgresql`.
- Para pruebas: `spring-security-test`, `spring-boot-testcontainers` y `org.testcontainers:postgresql`.

Frontend (`package.json`):

- `react-router`.
- Para desarrollo: `vitest`, `jsdom`, `@testing-library/react` y `@testing-library/jest-dom`.

Infraestructura: agregar **Mailpit** a `compose.yaml` (SMTP en `127.0.0.1:1025` y bandeja web en `127.0.0.1:8025`).

## Base de datos

Una migración por tarea: `V1__crear_administrador.sql` (tarea 1) y `V2__crear_token_recuperacion.sql` (tarea 6), para no crear tablas antes de que exista el código que las usa.

```sql
administrador(
  id bigserial PK,
  correo varchar(254) NOT NULL UNIQUE,         -- guardado en minúsculas
  hash_contrasena varchar(100) NOT NULL,       -- BCrypt
  version_credenciales integer NOT NULL DEFAULT 0,
  creado_en timestamptz NOT NULL DEFAULT now()
)
token_recuperacion(
  id bigserial PK,
  administrador_id bigint NOT NULL REFERENCES administrador(id),
  hash_token char(64) NOT NULL UNIQUE,         -- SHA-256 del token; el token nunca se guarda
  vence_en timestamptz NOT NULL,
  usado_en timestamptz,                        -- NULL = no utilizado
  creado_en timestamptz NOT NULL DEFAULT now()
)
```

Para el token alcanza con SHA-256 y no hace falta BCrypt: el token es aleatorio (32 bytes de `SecureRandom`), así que no se puede adivinar por diccionario.

## API

| Método y ruta | Acceso | Cuerpo | Respuestas |
|---|---|---|---|
| `GET /api/acceso/sesion` | público | - | `200 {correo}` con sesión; `401` sin sesión. También deja la cookie `XSRF-TOKEN`. |
| `POST /api/acceso/login` | público y CSRF | `{correo, contrasena}` | `204` y cookie de sesión; `400` si faltan datos; `401` si las credenciales son inválidas; `429` si se superó el límite. El login renueva el token CSRF (borra `XSRF-TOKEN`), así que React debe volver a consultar `GET /api/acceso/sesion` antes del siguiente POST. |
| `POST /api/acceso/logout` | autenticado y CSRF | - | `204`. |
| `POST /api/acceso/recuperacion` | público y CSRF | `{correo}` | Siempre `202` con el mismo mensaje; `429` si se superó el límite. |
| `POST /api/acceso/recuperacion/confirmar` | público y CSRF | `{token, nuevaContrasena}` | `204`; `400` si el enlace es inválido, venció o ya se usó (un único mensaje para los tres casos); `422` si la contraseña no cumple la política. |
| `/api/admin/**` y cualquier otra ruta no pública | autenticado | - | `401` sin sesión. Todavía no hay operaciones privadas reales: las pruebas usan una ruta que solo existe en el código de test. |

Los errores usan `ProblemDetail` (RFC 9457): `{type, title, status, detail}`, más `errores` por campo en las validaciones. `/api/estado` sigue siendo público.

El enlace de recuperación es `{APP_URL_PUBLICA}/admin/recuperar/nueva#token=...`. Va en el **fragmento** (`#`) porque el navegador no lo envía al servidor, así que no queda en los logs de acceso ni en el header `Referer`.

## Backend: paquete `com.catalogoropa.seguridad`

- `Administrador` y `AdministradorRepository`: entidad y repositorio. `cambiarContrasena(hash)` también incrementa `versionCredenciales`.
- `PoliticaContrasena`: valida la regla de 8 caracteres, mayúscula, minúscula, número y carácter especial. La usan el comando de alta y la recuperación, para no duplicar la regla.
- `ConfiguracionSeguridad`: define `SecurityFilterChain` (rutas públicas y privadas, `401` como entry point, CSRF y logout), `AuthenticationManager` y la estrategia de sesión al iniciar sesión (cambio de id y renovación del token CSRF). Spring Security 6.5 no trae `csrf.spa()`, así que se usa `CookieCsrfTokenRepository` con `CsrfTokenRequestAttributeHandler`. El `SecurityFilterChain` solo se crea con servidor web, porque el comando `crear-admin` arranca sin él.
- `ConfiguracionContrasenas`: el `PasswordEncoder` (BCrypt), separado porque también lo usa el comando.
- `AdministradorUserDetailsService`: carga el administrador por correo para Spring Security y lo devuelve como `AdministradorAutenticado`, que además del correo conserva la `versionCredenciales` con la que se inició sesión. Ese objeto queda guardado en la sesión.
- `InicioDeSesion`: verifica las credenciales, aplica el límite de intentos (5 fallos por correo y 20 por IP en una ventana deslizante de 15 minutos; un login exitoso borra los fallos del correo) y registra cada intento en los logs.
- `DatosDeRegistro`: enmascara correos (`a***@ejemplo.com`) y quita caracteres de control antes de escribirlos en los logs.
- `AccesoController`: login y sesión; el login delega en `InicioDeSesion` y responde `429` con `Retry-After` cuando hay bloqueo (respuesta compartida con la recuperación en `ManejadorErroresSeguridad`). El logout lo resuelve directamente Spring Security, configurado en `ConfiguracionSeguridad` (invalida la sesión, borra la cookie y responde `204`). El login guarda el contexto en la sesión, cambia el id de sesión para evitar la fijación de sesión.
- `FiltroVersionCredenciales`: si la versión del `AdministradorAutenticado` de la sesión no coincide con la de la base, invalida la sesión y continúa sin autenticación. Las rutas privadas responden `401` y las públicas, como el login, siguen funcionando.
- `LimitadorDeIntentos`: guarda en memoria las horas de los últimos fallos de cada clave (ventana deslizante). Recibe un `Clock` para poder testearlo sin esperar. Cada flujo usa sus propias instancias: correo e IP para el login, y lo mismo para la recuperación.
- `TokenRecuperacion` y `TokenRecuperacionRepository`: el token, su hash, su vigencia y uso único. Para confirmar, la fila se lee con bloqueo (`PESSIMISTIC_WRITE`), así dos confirmaciones simultáneas no pueden usar el mismo token.
- `RecuperacionContrasena` y `RecuperacionController`: el pedido aplica los límites, lo registra y responde `202` enseguida. La confirmación, en una transacción, marca el token como usado y cambia la contraseña.
- `EnvioEnlaceRecuperacion` (`@Async`): busca la cuenta, borra los enlaces anteriores sin usar, guarda el nuevo y envía el correo con `JavaMailSender`. Se ejecuta en segundo plano para que el tiempo de respuesta no revele si el correo existe. El token se guarda antes del envío y fuera de una transacción abierta: si el envío falla, los enlaces anteriores ya quedaron invalidados y el nuevo no le llegó a nadie, así que hay que pedir otro.
- `CrearAdministradorComando`: se activa con el argumento `crear-admin`, arranca sin servidor web, pide los datos con `System.console()` (`readPassword` no muestra la contraseña) y termina.
- Fuera del paquete: `ManejadorDeErrores` (`@RestControllerAdvice`, compartido) para validaciones y `ProblemDetail`. Pendiente: por ahora alcanzan las respuestas `400` por defecto de Spring.

## Frontend

```
src/
├── main.jsx
├── app/App.jsx                     rutas con React Router
├── app/EstadoServidor.jsx          página pública provisoria (estado del backend)
├── pruebas/configuracion.js        preparación de Vitest (jest-dom y limpieza)
├── servicios/api.js                fetch: JSON, lee XSRF-TOKEN, interpreta ProblemDetail
└── funcionalidades/acceso/
    ├── SesionContext.jsx           estado de la sesión (GET /api/acceso/sesion)
    ├── RutaProtegida.jsx           redirige a /admin/login si no hay sesión
    ├── PantallaLogin.jsx
    ├── PantallaSolicitarRecuperacion.jsx
    ├── PantallaNuevaContrasena.jsx lee el token del fragmento de la URL
    ├── politicaContrasena.js       validación de cortesía (el backend decide)
    └── PanelInicio.jsx             panel mínimo con botón de cerrar sesión
```

La página pública actual (estado del servidor) queda en `/` hasta la etapa de catálogo. `SesionProvider` envuelve solo las rutas `/admin/**`, así las páginas públicas no consultan la sesión. Cuando falta la cookie `XSRF-TOKEN` (por ejemplo, después de iniciar o cerrar sesión), `api.js` consulta `GET /api/acceso/sesion` antes de enviar el POST.

## Configuración por entorno

`MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`, `MAIL_FROM`, `APP_URL_PUBLICA` y `COOKIE_SECURE`. En desarrollo apuntan a Mailpit, `http://localhost:5173` y `false`. Nada secreto queda en el repositorio.

## Pruebas

- **Unitarias:** `PoliticaContrasena` (cada regla y sus límites), `LimitadorDeIntentos` (bloqueo, ventana vencida y claves independientes, con un `Clock` fijo) y la lógica del token (vencimiento a los 30 min y uso único).
- **Integración** (Spring Boot, MockMvc y Testcontainers):
  - Login válido e inválido.
  - Una ruta privada sin sesión, con sesión y después del logout.
  - Un POST sin token CSRF da `403`.
  - El límite de login da `429`.
  - Recuperación con un correo existente y con uno inexistente: la misma respuesta. El correo enviado se captura con un `JavaMailSender` de prueba.
  - Confirmar con un token vigente, vencido o reutilizado.
  - Al recuperar la contraseña, se invalida una sesión abierta.
  - Una falla de envío conserva la contraseña.
  - El comando no crea un segundo administrador.
  - La contraseña y el token no aparecen en los logs (con `OutputCaptureExtension`).
- **Frontend** (Vitest): el login muestra un error si falla, `RutaProtegida` redirige sin sesión y el formulario de nueva contraseña valida la política.

## Riesgos y limitaciones

- `System.console()` devuelve `null` dentro de `mvn spring-boot:run`, por eso el comando se documenta con `java -jar target/<jar> crear-admin`.
- Detrás del proxy de la plataforma de despliegue, la IP real llega en `X-Forwarded-For`. Hay que configurar `server.forward-headers-strategy` en la etapa 7, porque si no el límite por IP vería siempre la misma dirección.
- Las sesiones y los contadores en memoria se pierden al reiniciar y suponen una única instancia (ADR 0001).
- Cualquiera puede bloquear el acceso del administrador durante 15 minutos fallando 5 veces con su correo. Es la contrapartida conocida del límite por cuenta: si ocurre, se espera o se reinicia el backend.
- El envío del enlace corre en el ejecutor de tareas de Spring, en memoria: si el backend se reinicia justo después de un pedido, ese correo se pierde y hay que volver a pedirlo.
- En las pruebas, los métodos `@Async` se ejecutan en el mismo hilo (`SyncTaskExecutor`), así que no se prueba que el envío realmente ocurra en segundo plano.
