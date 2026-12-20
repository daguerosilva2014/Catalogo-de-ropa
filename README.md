# Catálogo de ropa

[![Licencia: MIT](https://img.shields.io/badge/licencia-MIT-blue.svg)](LICENSE)

**Español** · [English](README.en.md)

Aplicación web para un emprendimiento de ropa: un catálogo público con consultas por WhatsApp y un panel privado para administrar prendas, stock, ventas y devoluciones.

El negocio vende por WhatsApp, Instagram y en persona, y controlaba la mercadería a mano. Con este sistema, los clientes ven qué hay disponible antes de escribir, y cada venta actualiza el stock sin importar por qué canal se hizo.

![Catálogo público con prendas, precios y disponibilidad](docs/img/catalogo.png)

<sub>Las capturas usan prendas, precios y clientes ficticios.</sub>

## Funcionalidades

**Catálogo público**

- Prendas por categoría, con filtros de precio y talle y fotos por color.
- Disponibilidad de cada talle, sin revelar cuántas unidades quedan.
- Carrito que vuelve a verificar stock y precios, y abre WhatsApp con la consulta lista para enviar.

**Panel de administración**

- Prendas con variantes de talle y color, fotos y control de publicación.
- Ingresos, ajustes e historial de movimientos de stock.
- Ventas por canal, devoluciones parciales y anulaciones que reponen unidades.
- Texto del mensaje de WhatsApp editable, con vista previa.
- Recuperación de contraseña por correo.

## Capturas

**Detalle de una prenda: colores y talles, sin revelar cuántas unidades quedan**

![Detalle de una prenda: colores y talles, sin revelar cuántas unidades quedan](docs/img/producto.png)

**El carrito vuelve a verificar precios y stock antes de abrir WhatsApp**

![El carrito vuelve a verificar precios y stock antes de abrir WhatsApp](docs/img/carrito-precio-cambiado.png)

**Una prenda en borrador muestra qué le falta para publicarse**

![Una prenda en borrador muestra qué le falta para publicarse](docs/img/requisitos-publicacion.png)

**Stock por talle y color, con ingresos y ajustes**

![Stock por talle y color, con ingresos y ajustes](docs/img/variantes-stock.png)

**Historial de movimientos: ventas, devoluciones, ingresos y ajustes**

![Historial de movimientos: ventas, devoluciones, ingresos y ajustes](docs/img/movimientos-stock.png)

**Venta con una devolución parcial registrada**

![Venta con una devolución parcial registrada](docs/img/venta.png)

**Mensaje de WhatsApp editable, con vista previa**

![Mensaje de WhatsApp editable, con vista previa](docs/img/mensaje-whatsapp.png)

## Arquitectura

Es un monolito Spring Boot organizado por módulos de negocio, con un frontend React separado y PostgreSQL.

```mermaid
flowchart LR
    C[Cliente] --> R[React]
    A[Administrador] --> R
    R -->|API REST| B[Spring Boot]
    B --> P[(PostgreSQL)]
    B --> F[Almacenamiento de fotos]
    B --> S[Correo SMTP]
    R -->|abre la consulta| W[WhatsApp]
```

Los módulos, el modelo de datos y las reglas están en [docs/arquitectura.md](docs/arquitectura.md).

## Stack

| Área | Tecnologías |
|---|---|
| Backend | Java 21, Spring Boot 3.5, Spring Security, Spring Data JPA, Flyway |
| Base de datos | PostgreSQL 17 |
| Frontend | React 19, React Router, Vite |
| Pruebas | JUnit 5, MockMvc, Testcontainers, JaCoCo, Vitest, Testing Library |
| Desarrollo | Docker Compose, Mailpit |

## Decisiones técnicas

Las decisiones importantes están en [5 ADR](docs/adr/README.md), con sus alternativas y consecuencias:

| Problema | Solución | ADR |
|---|---|---|
| Dos ventas simultáneas no deben vender la misma unidad | Bloqueo pesimista de cada variante, siempre en el mismo orden para evitar *deadlocks* | [0003](docs/adr/0003-concurrencia-del-stock-con-bloqueo-pesimista.md) |
| Un doble envío no debe reponer más unidades de las vendidas | Bloqueo de la venta antes de validar devoluciones y anulaciones | [0005](docs/adr/0005-bloqueo-de-la-venta-en-devoluciones-y-anulaciones.md) |
| El archivo de una foto y su registro no comparten transacción | Orden de escritura y compensación: nunca queda un registro sin su foto | [0004](docs/adr/0004-almacenamiento-de-imagenes.md) |
| La sesión del panel no debe quedar expuesta a JavaScript | Cookie `HttpOnly`, protección CSRF e invalidación de sesiones al cambiar la contraseña | [0001](docs/adr/0001-autenticacion-con-spring-security-y-sesion.md) |

Las pruebas de concurrencia lanzan operaciones simultáneas y fallan si se quitan los bloqueos.

## Probarlo en local

Hacen falta Java 21, Maven, Node.js (22.22.2, 24.15 o 26 en adelante) y Docker.

```bash
git clone https://github.com/daguerosilva2014/Catalogo-de-ropa.git
cd Catalogo-de-ropa
docker compose up -d
cd backend
mvn package -DskipTests
java -jar target/catalogo-ropa-0.0.1-SNAPSHOT.jar crear-admin   # pide correo y contraseña
APP_WHATSAPP_NUMERO=5491100000000 java -jar target/catalogo-ropa-0.0.1-SNAPSHOT.jar
```

En otra terminal, desde la raíz:

```bash
cd frontend
npm ci
npm run dev
```

- **Catálogo:** `http://localhost:5173`. Aparece vacío hasta que publiques una prenda.
- **Panel:** `http://localhost:5173/admin`

El número de WhatsApp del ejemplo es ficticio; reemplazalo para probar el envío. Hay más detalles en la [guía de desarrollo](docs/desarrollo.md).

## Pruebas

```bash
cd backend && mvn test                       # necesita Docker
cd frontend && npm ci && npm test && npm run build
```

Son más de 300 pruebas automáticas. Las de integración del backend corren contra un PostgreSQL real con Testcontainers.

## Estado y limitaciones

- Todavía no está desplegado. Falta definir el alojamiento, el proveedor de correo y los backups.
- Las fotos se guardan en una carpeta local. Para producción está previsto Cloudflare R2, detrás de una interfaz que ya existe.
- Las sesiones y los límites de intentos se guardan en memoria, así que solo admite una instancia del backend.
- Los avisos de reposición para prendas agotadas están pendientes.

## Documentación

- [Arquitectura](docs/arquitectura.md): módulos, modelo de datos, reglas y seguridad
- [API REST](docs/api.md): endpoints y errores
- [Desarrollo](docs/desarrollo.md): entorno local y configuración
- [Decisiones de arquitectura (ADR)](docs/adr/README.md)

## Autor

**Daniel Aguero Silva**, estudiante de Ingeniería en Sistemas · [GitHub](https://github.com/daguerosilva2014)

El código se distribuye bajo la licencia [MIT](LICENSE). El nombre y el logo de la tienda no están incluidos en ella.
