# Shopping Cart API 🛒

A REST API that models a shopping cart backed by a small product catalog: create products and carts, list cart items with totals, add, update and remove items. Prices and stock come from the products. Data is stored in MySQL, and every cart change publishes a business event that downstream consumers (analytics, inventory, notifications, payment) react to.

Built with **Java 21**, **Spring Boot 4.2**, **Spring Data JPA** and **MySQL 8.4**, as a take-home assignment for Trackunit.

## 📌 Table of Contents

- [🌐 Overview](#-overview)
- [⚙️ Features](#️-features)
- [💻 Technologies Used](#-technologies-used)
- [📁 Project Structure](#-project-structure)
- [🚀 How to Run the Project](#-how-to-run-the-project)
- [📄 API Endpoints](#-api-endpoints)
- [📏 Business Rules](#-business-rules)
- [📣 Events and Listeners](#-events-and-listeners)
- [🧾 Logging](#-logging)
- [🧠 Design Decisions and Trade-offs](#-design-decisions-and-trade-offs)
- [⚠️ Known Limitations](#️-known-limitations)
- [🔭 How the Design Could Evolve](#-how-the-design-could-evolve)
- [🤖 How I Used AI Tools](#-how-i-used-ai-tools)

## 🌐 Overview

The assignment asked for an API to list, add and remove cart items, with persistent storage and events for downstream services such as payment processing and analytics.

This implementation provides:

- A product catalog (name, brand, price, stock, description) with sample products loaded at startup
- Cart creation with a database-generated id
- Listing items with product details, line totals, total item count and total price
- Adding items by product id, at the product's price and within its stock
- Changing an item's quantity, and removing items
- Product price changes flowing into every cart that holds the product
- MySQL persistence, started with one Docker Compose command
- Spring Application Events, published only after the database transaction commits, consumed by four independent listeners

The code follows a layered architecture: Controller → Service → Repository, with DTOs at the API boundary.

## ⚙️ Features

- ✅ Five cart endpoints and four product endpoints
- 🏷️ Prices come from the product, never from the client
- 📦 Stock check: a cart cannot hold more of a product than is in stock
- 🔁 A product price change updates every cart holding it, with one event per affected cart
- 🧮 Totals (item count and price) calculated on every read, never stored
- 🧾 Request validation with clear `400` messages
- 🔒 Optimistic locking, so concurrent updates return `409` instead of silently losing data
- 📣 Five business events, each with a unique `eventId` and timestamp
- 👂 Four listeners that react only after a successful commit
- 🧱 Standard error format (RFC 9457 `ProblemDetail`) from a single exception handler
- 📜 Step-by-step logs, with one summary line per request showing status code and duration

## 💻 Technologies Used

| Technology | Purpose |
|---|---|
| Java 21 | Language (records, pattern matching) |
| Spring Boot 4.2 | Application framework |
| Spring Web MVC | REST controllers |
| Spring Data JPA / Hibernate 7 | Persistence |
| MySQL 8.4 | Relational database |
| Jakarta Bean Validation | Request validation |
| Spring Application Events | In-process event publishing |
| SLF4J / Logback | Logging |
| Maven (wrapper included) | Build, no local Maven install needed |
| Docker Compose | Runs MySQL locally |

## 📁 Project Structure

```bash
shopping-cart-api/
├── src/main/java/com/trackunit/shoppingcart/
│   ├── controller/      # CartController, ProductController, RequestLoggingFilter
│   ├── service/         # CartService, ProductService (business rules, publish events)
│   ├── repository/      # CartRepository, CartItemRepository, ProductRepository
│   ├── entity/          # Cart, CartItem, Product (JPA entities)
│   ├── dto/             # Request and response records
│   ├── event/           # The five event records
│   ├── listener/        # Analytics, Inventory, Notification, PaymentReadiness
│   ├── exception/       # Custom exceptions + GlobalExceptionHandler
│   └── ShoppingCartApiApplication.java
├── src/main/resources/
│   ├── application.properties
│   ├── schema.sql       # Table definitions, run on every start
│   └── data.sql         # Five sample products, inserted once
├── docker-compose.yml   # MySQL 8.4
├── mvnw / mvnw.cmd      # Maven wrapper
└── pom.xml
```

## 🚀 How to Run the Project

### Prerequisites

- Java 21
- Docker Desktop (running)

### 1️⃣ Clone the repository

```bash
git clone https://github.com/puji4ml/shopping-cart-api.git
cd shopping-cart-api
```

### 2️⃣ Start MySQL

```bash
docker compose up -d
```

This starts MySQL 8.4 on `localhost:3306` with a database named `shopping_cart`. Data is kept in a Docker volume, so it survives restarts.

### 3️⃣ Run the application

```bash
./mvnw spring-boot:run        # macOS / Linux
mvnw.cmd spring-boot:run      # Windows
```

The API runs at `http://localhost:8080`. Tables are created on first start from `schema.sql`, and five sample products (ids 1 to 5) are loaded from `data.sql`.

### Configuration (optional)

Database credentials are read from environment variables, with local defaults that match `docker-compose.yml`:

| Variable | Default | Used by |
|---|---|---|
| `DB_USERNAME` | `cart` | App and MySQL container |
| `DB_PASSWORD` | `cart` | App and MySQL container |
| `DB_ROOT_PASSWORD` | `root` | MySQL container only |

### Stopping

```bash
docker compose down       # stop MySQL, keep data
docker compose down -v    # stop MySQL and delete all data
```

## 📄 API Endpoints

### 🏷️ Products

| Method | Endpoint | Purpose | Success |
|---|---|---|---|
| `POST` | `/api/products` | Create a product | `201` |
| `GET` | `/api/products` | List all products | `200` |
| `GET` | `/api/products/{productId}` | Get one product | `200` |
| `PATCH` | `/api/products/{productId}` | Change price, stock, or both | `200` |

### 🛒 Carts

| Method | Endpoint | Purpose | Success |
|---|---|---|---|
| `POST` | `/api/carts` | Create a cart | `201` |
| `GET` | `/api/carts/{cartId}/items` | List items with totals | `200` |
| `POST` | `/api/carts/{cartId}/items` | Add an item | `201` new item, `200` existing item's quantity increased |
| `PATCH` | `/api/carts/{cartId}/items/{productId}` | Change an item's quantity | `200` |
| `DELETE` | `/api/carts/{cartId}/items/{productId}` | Remove an item | `204` |

### 🆕 Create a product

```bash
curl -X POST http://localhost:8080/api/products \
  -H "Content-Type: application/json" \
  -d '{"name": "Impact Driver", "brand": "Makita", "price": 89.90, "inventory": 8, "description": "18V impact driver"}'
```

```json
{ "id": 6, "name": "Impact Driver", "brand": "Makita", "price": 89.90, "inventory": 8, "description": "18V impact driver" }
```

`name`, `price` and `inventory` are required. Use the returned `id` when adding the product to a cart.

### 🛒 Create a cart

```bash
curl -X POST http://localhost:8080/api/carts
```

```json
{ "cartId": 1, "createdAt": "2026-12-06T12:59:15.002201" }
```

### ➕ Add an item

```bash
curl -X POST http://localhost:8080/api/carts/1/items \
  -H "Content-Type: application/json" \
  -d '{"productId": 1, "quantity": 2}'
```

```json
{ "productId": 1, "name": "Cordless Drill", "brand": "Bosch", "unitPrice": 129.99, "quantity": 2, "lineTotal": 259.98 }
```

The price comes from the product. Adding the same product again increases its quantity.

### 📋 List items

```bash
curl http://localhost:8080/api/carts/1/items
```

```json
{
  "cartId": 1,
  "items": [
    { "productId": 1, "name": "Cordless Drill", "brand": "Bosch", "unitPrice": 129.99, "quantity": 3, "lineTotal": 389.97 },
    { "productId": 3, "name": "Work Gloves", "brand": "Ansell", "unitPrice": 9.99, "quantity": 6, "lineTotal": 59.94 }
  ],
  "totalItems": 9,
  "totalPrice": 449.91
}
```

`totalItems` is the sum of quantities; `totalPrice` is the sum of the line totals.

### ✏️ Change an item's quantity

```bash
curl -X PATCH http://localhost:8080/api/carts/1/items/3 \
  -H "Content-Type: application/json" \
  -d '{"quantity": 6}'
```

### ❌ Remove an item

```bash
curl -X DELETE http://localhost:8080/api/carts/1/items/3
```

### 💲 Change a product's price

```bash
curl -X PATCH http://localhost:8080/api/products/1 \
  -H "Content-Type: application/json" \
  -d '{"price": 119.99}'
```

Every cart holding product 1 now shows `119.99`, and each of those carts gets an `ItemPriceChangedEvent`. Send `inventory` to change the stock instead, or both.

### Errors

Errors use the standard `ProblemDetail` format:

```json
{ "title": "Not Found", "status": 404, "detail": "Cart 999 not found" }
```

| Status | When |
|---|---|
| `400` | Validation failed, malformed JSON, empty PATCH body, quantity over 500, or quantity over the product's stock |
| `404` | Cart or product does not exist, or the product is not in the cart |
| `409` | Another request changed the same item at the same moment; retry |

## 📏 Business Rules

- A cart must be created before items can be added, and a product must exist before it can be added.
- Quantity must be between 1 and 500, and never more than the product's stock. Both limits are checked after adding to an existing item, too.
- Stock is checked, not reserved: adding to a cart does not reduce `inventory` (that would happen at checkout).
- The cart item price is copied from the product when the item is added. When the product price changes, every cart holding it is updated to the new price.
- The client never sends a price for a cart item. A product price must be greater than 0 with at most 2 decimal places.
- Adding an existing product increases its quantity.
- `PATCH` and `DELETE` on a product that is not in the cart return `404`. `PATCH` never creates an item.
- Removing an item removes it completely.

## 📣 Events and Listeners

The services publish an event for each cart change. Events state facts ("item added"), not commands. Each carries `eventId` (UUID), `occurredAt`, `cartId` and the relevant details.

| Event | Published when |
|---|---|
| `CartCreatedEvent` | A cart is created |
| `ItemAddedEvent` | A product not yet in the cart is added |
| `ItemQuantityUpdatedEvent` | An existing item's quantity changes (via add or PATCH); carries new quantity and the change |
| `ItemPriceChangedEvent` | A product's price changes and the product is in this cart; one event per affected cart, carrying old and new price |
| `ItemRemovedEvent` | An item is removed |

### Which listener consumes what

| Listener | Created | Added | Quantity | Price | Removed |
|---|:-:|:-:|:-:|:-:|:-:|
| `AnalyticsEventListener` (all cart activity) | ✅ | ✅ | ✅ | ✅ | ✅ |
| `InventoryEventListener` (product demand) | | ✅ | ✅ | | ✅ |
| `NotificationEventListener` (price change alerts) | | | | ✅ | |
| `PaymentReadinessEventListener` (checkout total must be recalculated) | | ✅ | ✅ | ✅ | ✅ |

The listeners are stand-ins for downstream services and only log what a real service would do. The payment listener does not charge anything: payment happens at checkout, which is outside this assignment.

### How delivery works

- Listeners use `@TransactionalEventListener(phase = AFTER_COMMIT)`. They run only if the database transaction commits, so a rolled-back change never produces an event.
- Listeners run synchronously, one after another, on the request thread.
- Each listener catches its own exceptions. A failing listener cannot stop the others or turn a saved change into a `500` response.
- Adding a new consumer means adding one class. The services do not change.

Example output for one product price change, with the product in two carts:

```
ProductService: updateProduct started (product=1, price=119.99, inventory=40)
ProductService: price 129.99 -> 119.99
ProductService: new price copied into 2 cart(s)
ProductService: updateProduct done (product=1, price=119.99, inventory=40)
Analytics: cart 1 product 1 price 129.99 -> 119.99
Notification: would tell owner of cart 1 that product 1 changed price 129.99 -> 119.99
Payment: cart 1 total changed (product 1 price changed), checkout amount must be recalculated
Analytics: cart 2 product 1 price 129.99 -> 119.99
Notification: would tell owner of cart 2 that product 1 changed price 129.99 -> 119.99
Payment: cart 2 total changed (product 1 price changed), checkout amount must be recalculated
PATCH /api/products/1 -> 200 (287 ms)
```

## 🧾 Logging

| Level | What is logged |
|---|---|
| `INFO` | Start and end of each operation, every listener, one summary line per request (`METHOD path -> status (ms)`) |
| `WARN` | Rejected requests (400, 404, 409) with the reason |
| `DEBUG` | Intermediate steps (item found or created, old → new values) and SQL statements without parameter values |

To reduce output, set both `DEBUG` entries in `application.properties` to `INFO`.

## 🧠 Design Decisions and Trade-offs

| Decision | Why | Trade-off |
|---|---|---|
| Spring Boot 4.2 instead of the planned 3.5 | 3.5 has reached the end of open-source support and is no longer offered by Spring Initializr | Most online examples still show 3.x |
| MySQL in Docker Compose | Real MySQL that a reviewer starts with one command | Requires Docker |
| `schema.sql` + Hibernate `validate` | Tables, keys and indexes are visible in one file; the app refuses to start if entities and tables differ | Schema changes need manual SQL (no migration tool) |
| Explicit "create cart" endpoint | Clients get a server-generated id instead of inventing one | One extra call before adding items |
| Product catalog as the price source | The server, not the client, decides prices; stock can be checked | A catalog API beyond what the assignment asked for |
| Price copied into the cart item and kept in sync | Cart reads need no price lookup, and each change produces an explicit `ItemPriceChangedEvent` per cart | A price change updates every affected cart in one transaction (see limitations) |
| Stock checked, not reserved | One simple rule; reserving stock needs checkout and harder concurrency handling | Two carts can each hold the last unit |
| Products added by id, not name | Names are not unique (two brands can sell a "Drill") | The client looks up the id first |
| `PATCH` for updates | Fields are optional, which is a partial update | |
| Separate quantity and price events | Each consumer subscribes only to what it cares about | |
| `@ManyToOne` link from `CartItem` to `Product`, fetched with a join | Every cart read needs the product name and brand; one SQL query loads items and products together | |
| Optimistic locking (`@Version`) | Prevents lost updates when two requests change the same item | The client must retry on `409` |
| Unique key on `(cart_id, product_id)` | One row per product per cart; also serves as the index for cart lookups | Two simultaneous first adds: one gets `409` |
| Synchronous listeners | Simple and predictable; the listeners only log | A slow listener would slow the response |
| Plain `cartId` in `CartItem` instead of a JPA relationship | The code never navigates from item to cart; the database foreign key still enforces integrity | |
| No Lombok | Plain records and getters; nothing generated behind the scenes | Slightly more code in the entities |

## ⚠️ Known Limitations

- Events are in-memory. If the application crashes after a commit but before the listeners run, those events are lost. `AFTER_COMMIT` prevents events for rolled-back changes, but it does not guarantee delivery. This demonstrates in-process event-driven design, not guaranteed delivery to independent services.
- Listeners run in the same process as the API, so they cannot be deployed or scaled separately.
- There is no authentication. Anyone who knows a cart id can change that cart.
- A product price change updates every cart holding the product inside one transaction. That is fine for a few carts, but with thousands it becomes one large, slow transaction, and a concurrent change to any one of those cart items makes the whole price update fail with `409`.
- An item added at the same moment as a price change can keep the old price, because the price update only sees cart rows that were already committed.
- Products cannot be deleted. The chosen design is a hard delete that also removes the product from every cart and publishes an `ItemRemovedEvent` for each; it was left out to keep the scope focused.
- Automated tests are not written yet. All behaviour above was verified by hand with curl.

### Listeners deliberately not built

- Audit history: an audit log must be complete, and in-memory events can be lost. A correct audit row would be written in the same transaction as the change (or come from an outbox), not from an event listener.
- Pricing: a pricing component owns prices and feeds the cart. Here that is the product catalog, which pushes price changes into carts, so a listener reacting to cart prices would be backwards.

## 🔭 How the Design Could Evolve

### Reliable event delivery

- Transactional outbox: write each event to an `outbox` table in the same transaction as the cart change, then publish it from a background process, so nothing is lost on a crash.
- Kafka or RabbitMQ to deliver events to services running in other processes.
- Idempotent consumers, using the `eventId` already on every event to skip duplicates.
- Retries and a dead-letter queue for events that keep failing.

### Scaling

- The API is stateless, so it can run as several instances behind a load balancer. Optimistic locking keeps concurrent writes safe across instances.
- Slow consumers would move to asynchronous processing or a message broker so they no longer delay responses.

### New downstream consumers

- Today: add one listener class. With a broker: a new service subscribes to the topic, with no change to the cart service.

### Product price changes at scale

- The product update would publish one `ProductPriceChangedEvent`, and a separate consumer would update carts in small batches, instead of one transaction touching every cart.

### Other improvements

- Authentication, with carts owned by users
- Product deletion (hard delete, removing the product from carts with an `ItemRemovedEvent` each)
- Stock reservation at checkout
- Automated unit and integration tests, including a rollback test proving `AFTER_COMMIT` listeners do not fire
- Schema migrations (Flyway) instead of `schema.sql`

## 🤖 How I Used AI Tools

I built this with Claude Code as a pair programmer, I made every design decision; the AI proposed options, explained trade-offs and wrote code I reviewed.