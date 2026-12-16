# Guía de desarrollo

## Requisitos

- Java 21 y Maven 3.6.3 o superior
- Node.js (22.22.2, 24.15 o 26 en adelante)
- Docker

## Levantar el entorno

Desde la raíz, cada bloque en su propia terminal:

```bash
docker compose up -d
cd backend && mvn spring-boot:run
```

```bash
cd frontend
npm ci
npm run dev
```

| Dirección | Contenido |
|---|---|
| `http://localhost:5173` | Catálogo público |
| `http://localhost:5173/admin` | Panel de administración |
| `http://localhost:8025` | Mailpit, que muestra los correos sin enviarlos |

Flyway aplica las migraciones al arrancar. PostgreSQL usa el puerto 5433, para no chocar con otra instalación. Vite reenvía `/api` e `/imagenes` al backend en `localhost:8080`.

## Crear el administrador

Se hace una sola vez, con PostgreSQL en ejecución y desde una terminal interactiva:

```bash
cd backend
mvn package -DskipTests
java -jar target/catalogo-ropa-0.0.1-SNAPSHOT.jar crear-admin
```

Si ya existe un administrador, el comando no lo modifica. No funciona con `mvn spring-boot:run`, porque Maven no ofrece una terminal interactiva.

## Pruebas

| Suite | Comando | Detalle |
|---|---|---|
| Backend | `cd backend && mvn test` | Necesita Docker. Usa un PostgreSQL temporal |
| Cobertura | `cd backend && mvn verify` | Informe en `backend/target/site/jacoco/index.html` |
| Frontend | `cd frontend && npm test` | No necesita el backend |
| Análisis estático | `cd frontend && npm run lint` | |
| Compilación del frontend | `cd frontend && npm run build` | |

## Variables de entorno

Los valores por defecto sirven solo para desarrollo.

| Variable | Uso |
|---|---|
| `DB_URL`, `DB_USER`, `DB_PASSWORD` | Conexión a PostgreSQL |
| `APP_WHATSAPP_NUMERO` | Número que recibe las consultas: solo dígitos, con código de país. Sin él, las consultas responden 503 |
| `APP_IMAGENES_DIRECTORIO` | Carpeta de las fotos; por defecto, `imagenes` dentro de donde se ejecuta el backend |
| `APP_URL_PUBLICA` | Dirección del frontend, usada en los enlaces de recuperación |
| `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`, `MAIL_FROM` | Correo saliente |
| `COOKIE_SECURE` | `true` cuando se usa HTTPS |
| `FORWARD_HEADERS_STRATEGY` | `native` detrás de un proxy, para limitar los intentos por la IP de cada cliente |
