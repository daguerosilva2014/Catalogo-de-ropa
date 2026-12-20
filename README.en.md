# Clothing Catalog

[![License: MIT](https://img.shields.io/badge/license-MIT-blue.svg)](LICENSE)

[Español](README.md) · **English**

A web application for a small clothing business: a public catalog with WhatsApp inquiries, and a private panel to manage products, stock, sales and returns.

The business sells through WhatsApp, Instagram and in person, and used to track its stock by hand. With this system, customers can see what is available before they write, and every sale updates the stock, whatever the channel.

![Public catalog with products, prices and availability](docs/img/catalogo.png)

<sub>Screenshots use fictitious products, prices and customers. The user interface, code and detailed documentation are in Spanish.</sub>

## Features

- **Public catalog:** categories, price and size filters, photos by color, and availability without revealing unit counts.
- **Cart:** checks stock and prices again, then opens WhatsApp with the inquiry ready to send.
- **Inventory:** size and color variants, stock entries, adjustments and a movement history.
- **Sales:** sales by channel, partial returns and cancellations that restock units.
- **Admin access:** session cookies, CSRF protection, attempt limits and password recovery by email.

## Screenshots

**Product page: colors and sizes, without revealing unit counts**

![Product page: colors and sizes, without revealing unit counts](docs/img/producto.png)

**The cart checks prices and stock again before opening WhatsApp**

![The cart checks prices and stock again before opening WhatsApp](docs/img/carrito-precio-cambiado.png)

**A draft product lists what it needs before it can be published**

![A draft product lists what it needs before it can be published](docs/img/requisitos-publicacion.png)

**Stock by size and color, with entries and adjustments**

![Stock by size and color, with entries and adjustments](docs/img/variantes-stock.png)

**Stock history: sales, returns, entries and adjustments**

![Stock history: sales, returns, entries and adjustments](docs/img/movimientos-stock.png)

**Sale with a partial return**

![Sale with a partial return](docs/img/venta.png)

**Editable WhatsApp message with a preview**

![Editable WhatsApp message with a preview](docs/img/mensaje-whatsapp.png)

## Stack

| Area | Technologies |
|---|---|
| Backend | Java 21, Spring Boot 3.5, Spring Security, Spring Data JPA, Flyway |
| Database | PostgreSQL 17 |
| Frontend | React 19, React Router, Vite |
| Testing | JUnit 5, MockMvc, Testcontainers, JaCoCo, Vitest, Testing Library |
| Development | Docker Compose, Mailpit |

## Engineering highlights

- **No overselling:** each sale locks its variants in a fixed order, which prevents lost updates and avoids deadlocks ([ADR 0003](docs/adr/0003-concurrencia-del-stock-con-bloqueo-pesimista.md)).
- **Safe returns:** the sale is locked before validating, so a double submission cannot restock more units than were sold ([ADR 0005](docs/adr/0005-bloqueo-de-la-venta-en-devoluciones-y-anulaciones.md)).
- **Photo consistency:** write order and compensation ensure that no record is left without its file ([ADR 0004](docs/adr/0004-almacenamiento-de-imagenes.md)).
- **Concurrency tests:** they run simultaneous operations and fail if the locks are removed.

## Run it locally

You need Java 21, Maven, Node.js (22.22.2, 24.15, or 26 and later), and Docker.

```bash
git clone https://github.com/daguerosilva2014/Catalogo-de-ropa.git
cd Catalogo-de-ropa
docker compose up -d
cd backend
mvn package -DskipTests
java -jar target/catalogo-ropa-0.0.1-SNAPSHOT.jar crear-admin   # asks for an email and password
APP_WHATSAPP_NUMERO=5491100000000 java -jar target/catalogo-ropa-0.0.1-SNAPSHOT.jar
```

In another terminal, from the project root:

```bash
cd frontend
npm ci
npm run dev
```

The catalog is at `http://localhost:5173`, and is empty until you publish a product. The panel is at `http://localhost:5173/admin`. The WhatsApp number above is fictitious.

## Tests

```bash
cd backend && mvn test                       # requires Docker
cd frontend && npm ci && npm test && npm run build
```

There are more than 300 automated tests. Backend integration tests run against a real PostgreSQL database with Testcontainers.

## Status and limitations

- It is not deployed yet. Hosting, an email provider and backups still need to be chosen.
- Photos are stored in a local folder. Cloudflare R2 is planned for production.
- Sessions and attempt limits are kept in memory, so only one backend instance is supported.
- Restock alerts for sold-out products are pending.

## Author

**Daniel Aguero Silva**, Information Systems Engineering student · [GitHub](https://github.com/daguerosilva2014)

The code is released under the [MIT License](LICENSE). The store's name and logo are not covered by it.
