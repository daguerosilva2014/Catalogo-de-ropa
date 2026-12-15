# Catálogo de ropa

Sistema para un emprendimiento de ropa: catálogo público, carrito con consultas por WhatsApp y panel privado para administrar productos, stock, ventas, devoluciones y avisos de reposición.

## Estado

Implementado:

- **Acceso al panel:** cuenta única de administrador, inicio y cierre de sesión con cookies y CSRF, límite de intentos y recuperación de contraseña por correo.
- **Productos e inventario:** categorías; prendas con precio común a sus variantes de talle y color; fotos por color; publicación con sus requisitos; stock inicial, ingresos, ajustes e historial de movimientos.
- **Catálogo público y carrito:** lista de prendas publicadas con categorías y filtros de precio y talle; detalle con fotos por color y disponibilidad de cada talle (sin revelar el stock); carrito que se conserva al recargar la página; consulta por WhatsApp que verifica stock y precios y abre el mensaje listo para enviar.
- **Ventas y devoluciones:** registro de ventas por canal con descuento de stock en una sola operación (si falta stock, no se confirma ninguna parte); datos históricos de cada prenda vendida; lista con búsqueda por nombre o teléfono del comprador; devoluciones parciales y totales que reponen stock; anulación de ventas cargadas por error, eligiendo qué unidades vuelven al stock.
- **Mensajes editables:** el administrador puede cambiar el texto de la consulta por WhatsApp del carrito, con marcadores (`{nombre}`, `{telefono}`, `{productos}`, `{total}`), vista previa y vuelta al texto original.

Pendiente: avisos de reposición (especificados y pospuestos: `specs/avisos-reposicion/`) y despliegue (ver `docs/05 - Plan de desarrollo.md`).

## Requisitos

- Java 21 y Maven 3.6.3 o posterior.
- Node.js compatible con Vite y npm (por ejemplo, Node 22.12 o posterior).
- Docker y Docker Compose con acceso al servicio de Docker.

## Iniciar en desarrollo

Desde la raíz del proyecto:

1. Iniciar PostgreSQL: `docker compose up -d`.
2. En otra terminal, ejecutar el backend: `cd backend && mvn spring-boot:run`.
3. En otra terminal, instalar y ejecutar el frontend: `cd frontend && npm install && npm run dev`.
4. Abrir la dirección que muestra Vite (normalmente http://localhost:5173). La página principal es el catálogo público; si no puede comunicarse con el backend, lo informa. El panel de administración está en http://localhost:5173/admin. La ruta http://localhost:8080/api/estado también permite comprobar el backend; no comprueba la conexión a PostgreSQL.

Al iniciar, el backend aplica automáticamente las migraciones de `backend/src/main/resources/db/migration` (Flyway). Una migración ya aplicada no se modifica: los cambios de esquema se agregan como un archivo nuevo.

Compose también inicia **Mailpit**, un servidor de correo falso para desarrollo: los correos de recuperación de contraseña no salen a internet y se pueden ver en http://localhost:8025.

Las fotos de las prendas se guardan en la carpeta `backend/imagenes` (se puede cambiar con la variable `APP_IMAGENES_DIRECTORIO`) y el backend las publica en `/imagenes/`. Esa carpeta no se incluye en Git.

El proxy de Vite envía las peticiones `/api` y `/imagenes` al backend local. PostgreSQL escucha solo en la máquina local, en el puerto 5433 (para no chocar con otras instalaciones que usen el 5432). Los datos persisten en un volumen de Docker; `docker compose down` detiene los servicios sin borrar ese volumen.

Para que funcionen las consultas del carrito, el backend necesita el número de WhatsApp del negocio en `APP_WHATSAPP_NUMERO`, solo con dígitos y el código de país (por ejemplo, `APP_WHATSAPP_NUMERO=5491123456789 mvn spring-boot:run`). Sin esa variable, el catálogo funciona y la consulta informa que no está disponible.

Las credenciales incluidas en Compose son solo para desarrollo local. El backend permite configurar `DB_URL`, `DB_USER` y `DB_PASSWORD` por variables de entorno. En otros entornos se deben configurar credenciales adecuadas fuera del código.

Al desplegar detrás de un proxy, configurar `FORWARD_HEADERS_STRATEGY=native` para que los límites de intentos por IP se apliquen a cada cliente y no al proxy (ver `docs/04 - Arquitectura.md`, sección 10.5).

## Crear la cuenta de administrador

La cuenta inicial se crea una sola vez con un modo especial del backend, con PostgreSQL en ejecución:

1. Generar el jar: `cd backend && mvn package` (también ejecuta las pruebas, por lo que requiere Docker).
2. Ejecutar en una terminal interactiva: `java -jar target/catalogo-ropa-0.0.1-SNAPSHOT.jar crear-admin`.

El comando pide el correo y la contraseña (dos veces, sin mostrarla), aplica las reglas de contraseña y termina. Si ya existe un administrador, no crea otro ni modifica el existente. Usa las mismas variables `DB_URL`, `DB_USER` y `DB_PASSWORD` que el backend. No funciona con `mvn spring-boot:run`, porque Maven no le entrega una terminal interactiva.

## Verificaciones

- Backend: `cd backend && mvn test`. Requiere Docker en ejecución: las pruebas de integración levantan un PostgreSQL temporal con Testcontainers, independiente de la base de desarrollo.
- Frontend: `cd frontend && npm test` (Vitest con jsdom; no necesita el backend).
- Compilación del frontend: `cd frontend && npm run build`.
- Cobertura del backend: `cd backend && mvn verify`. Ejecuta las pruebas y deja el informe de JaCoCo en `backend/target/site/jacoco/index.html`.
- Análisis estático del frontend: `cd frontend && npm run lint` (ESLint con las reglas recomendadas de JavaScript y de los hooks de React).

La documentación general está en `docs/` y las especificaciones y el plan inicial están en `specs/`.
