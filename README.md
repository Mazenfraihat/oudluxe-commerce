# oudluxe-commerce

A distributed order and inventory backend for Oudluxe, a seller of fragrance oils. Three independent Spring Boot services take orders from the online store, market booths and wholesale partners, reserve stock so a bottle is never sold twice, price each order by channel, show prices in USD, JOD and AED, and alert the owner when a scent runs low. The services talk to each other only through Kafka events; each one owns its data, kept in memory.

Video: https://youtu.be/VEWCxfhH6o8

## Architecture

```
   Customer        Owner        Hostinger store
      |              |                |
      | REST         | REST           | REST (webhook)
      v              v                v
 +---------------------+  order-events   +-----------------------+
 |   order-service     | --------------> |   inventory-service   |
 |   :8081             |                 |   :8082               |
 |   orders, pricing,  | <-------------- |   stock per SKU,      |
 |   currency, status  | inventory-events|   reserve, restock    |
 +---------------------+                 +-----------------------+
      |        |                                    |
      |        | order-events          inventory-events (LowStock)
      |        v                                    v
      |   +---------------------------------------------+
      |   |             notification-service            |
      |   |             :8083, logs only                |
      |   +---------------------------------------------+
      | REST (2 s timeout, cached 1 h)
      v
 Frankfurter API  (USD to JOD, AED)

 Kafka (single broker, KRaft, localhost:9092): topics order-events, inventory-events
```

An order is accepted as `PENDING`. order-service publishes `OrderPlaced`; inventory-service reserves every item inside one lock (all or nothing) and publishes `StockReserved` or `StockRejected`; order-service moves the order to `CONFIRMED` or `REJECTED` and publishes `OrderConfirmed` or `OrderRejected`; notification-service logs the customer and owner messages.

## Services

| Service | Port | Owns | Responsibility |
|---|---|---|---|
| order-service | 8081 | Orders | Public REST API, pricing, currency conversion, order status |
| inventory-service | 8082 | Stock per SKU | Reserve and release stock, restock, low-stock detection |
| notification-service | 8083 | Nothing | Logs customer and owner notifications |

The `contracts` module holds the Kafka event records and is the only code the services share. `acceptance-tests` boots the three services in one JVM for end-to-end tests.

## Tech stack

- Java 25, Maven multi-module with the Maven wrapper (`mvnw`)
- Spring Boot 4.2.0: Spring Web MVC, Bean Validation, Spring for Apache Kafka 4.2 (Jackson 3 JSON serializer and deserializer)
- Apache Kafka 4.0 in KRaft mode, run from `docker-compose.yml`
- Frankfurter v2 public exchange-rate API (no key)
- Tests: JUnit 5, AssertJ, Mockito, MockMvc, spring-kafka-test EmbeddedKafka, Awaitility

## Setup

Prerequisites: JDK 25, Docker with Docker Compose (for Kafka), and internet access for the exchange-rate API when you run the services for real. Tests need neither Docker nor the internet.

1. Start Kafka:

   ```
   docker compose up -d
   ```

2. Build the services:

   ```
   ./mvnw clean package -DskipTests
   ```

3. Start each service in its own terminal:

   ```
   java -jar inventory-service/target/inventory-service-1.0.0-SNAPSHOT-exec.jar
   java -jar notification-service/target/notification-service-1.0.0-SNAPSHOT-exec.jar
   java -jar order-service/target/order-service-1.0.0-SNAPSHOT-exec.jar
   ```

   Each service reads its own configuration file (`order-service.yml`, `inventory-service.yml`, `notification-service.yml`) so that all three can run in one JVM during acceptance tests. Override any value with Spring's usual mechanisms, for example `SPRING_KAFKA_BOOTSTRAP_SERVERS=host:9092` or `--oudluxe.frankfurter.base-url=...`.

   The services can start in any order and notification-service can be stopped at any time. A service that starts without a reachable broker waits for it on startup (about 40 seconds) and then continues.

4. Build and run every test:

   ```
   ./mvnw clean verify
   ```

5. Stop Kafka when you are done:

   ```
   docker compose down
   ```

## REST endpoints

OpenAPI 3.0.3 specs: [order-service](docs/openapi-order-service.yaml), [inventory-service](docs/openapi-inventory-service.yaml). Every error is `{"code": "...", "message": "..."}`.

| Service | Method and path | Purpose | Success | Errors |
|---|---|---|---|---|
| order-service | `GET /api/v1/products?currency=USD\|JOD\|AED` | Products priced in the currency (default USD) | 200 | 400 unsupported currency |
| order-service | `POST /api/v1/orders` | Place an order (items, channel, customer email, optional currency) | 202 with the PENDING order and a `Location` header | 400 validation, unknown SKU, wholesale under 12 units |
| order-service | `GET /api/v1/orders/{id}` | Order status, items, totals, currency | 200 | 400 id is not a UUID, 404 unknown order |
| order-service | `POST /api/v1/webhooks/hostinger` | Hostinger `order.created` webhook, adapted into an ONLINE order | 202 | 400 unsupported event type or invalid order |
| inventory-service | `GET /api/v1/stock` | Stock level and threshold for every SKU | 200 | |
| inventory-service | `POST /api/v1/stock/{sku}/restock` | Add units to a SKU (`{"quantity": n}`) | 200 | 400 quantity missing or not positive, 404 unknown SKU |

The Hostinger payload shape (`{"type": "order.created", "data": {"id", "customer": {"email"}, "line_items": [{"sku", "quantity"}]}}`) is an assumption: Hostinger documents the `type` and `data` envelope but publishes no order-created sample, so check the field names against a real test webhook.

Pricing by channel: ONLINE pays the list price, MARKET gets 10 percent off, WHOLESALE gets 25 percent off and needs at least 12 units in total across the order (otherwise 400).

Seed data: OUD-AMBER (35.00 USD, stock 20, threshold 5), MUSK-WHITE (25.00, 15, 5), ROSE-TAIF (40.00, 6, 5), CAR-OUD (12.00, 1, 1).

## Kafka events

Full field lists and JSON examples: [docs/events.md](docs/events.md). Every event carries `eventId` (UUID) and `occurredAt`.

| Event | Topic | Producer | Consumers |
|---|---|---|---|
| OrderPlaced | order-events | order-service | inventory-service |
| OrderConfirmed | order-events | order-service | notification-service |
| OrderRejected | order-events | order-service | notification-service |
| StockReserved | inventory-events | inventory-service | order-service |
| StockRejected | inventory-events | inventory-service | order-service |
| LowStock | inventory-events | inventory-service | notification-service |

Consumers are idempotent: an event whose `eventId` was already processed is skipped, so delivering the same `OrderPlaced` twice reserves stock once.

## Frankfurter exchange rates

order-service calls `GET https://api.frankfurter.dev/v2/rates?base=USD&quotes=JOD,AED` through `FrankfurterCurrencyAdapter` with a 2 second timeout. `CachingCurrencyConverter` caches each currency's rate for 1 hour using an injected `Clock`.

When the API is down, slow or returns something unusable, nothing fails: product prices come back in USD with `"ratesAvailable": false`, and orders are still accepted, priced and confirmed (a failed lookup is not cached, so the next request tries again). The test suite never contacts the real API; it uses a local stub HTTP server.

## Design patterns

| Pattern | Classes | Why |
|---|---|---|
| State | `OrderState`, `PendingState`, `ConfirmedState`, `RejectedState` (shared `TerminalState`) | The legal order transitions live in the states, and an illegal one throws, so no `if (status == ...)` chains |
| Strategy | `PricingStrategy`, `RetailPricing`, `MarketPricing`, `WholesalePricing` | Each channel's price rule is isolated and testable; a new channel adds a class |
| Factory | `PricingStrategyFactory` | Callers ask for a channel and never choose a pricing class |
| Builder | `Order.builder()`, `OrderBuilder` | One place validates an order before it exists, and `Order` stays immutable |
| Adapter | `FrankfurterCurrencyAdapter`, `HostingerWebhookAdapter` | External formats (Frankfurter JSON, Hostinger webhook) stop at the edge and the core only sees `PriceQuote` and `PlaceOrderCommand` |
| Observer | `EventPublisher` port, `KafkaEventPublisher`, `@KafkaListener` consumers | Services react to each other's events without knowing about each other |
| Template Method | `AbstractEventConsumer.consume()` | Duplicate skipping and recording are written once; subclasses only implement `handle()` |
| Repository | `OrderRepository`, `StockRepository`, in-memory implementations | The domain and application depend on ports, so storage can change without touching them |
| Proxy | `CachingCurrencyConverter` | Adds the 1 hour cache and the USD fallback without changing the adapter |
| Facade | `OrderService.placeOrder()` (also `StockService`) | One call validates, prices, saves and publishes, and the controller stays thin |

Class diagram with the stereotypes: [docs/class-diagram.puml](docs/class-diagram.puml). A refactoring review of the code is in [docs/refactoring.md](docs/refactoring.md).

## Testing

`./mvnw clean verify` runs 154 tests, all passing.

| Module | Tests | What they cover |
|---|---|---|
| order-service | 93 | Every state transition, each pricing strategy with exact totals, the factory, the builder validation, the webhook adapter, the caching proxy with a fake clock and a failing converter, the Frankfurter adapter against a local stub (parsing, errors, 2 second timeout), the template-method duplicate skip, the facade, MockMvc API tests |
| inventory-service | 36 | Stock rules, all-or-nothing reservation, LowStock, restock, a concurrency test where two threads reserve the last CAR-OUD and exactly one succeeds, MockMvc API tests |
| notification-service | 12 | Event to notification mapping, log lines, duplicate skip |
| acceptance-tests | 13 | AC1 to AC12 end to end, plus one test that notifications arrive when notification-service returns |

The acceptance tests boot the three services in one JVM against spring-kafka-test EmbeddedKafka on random ports, with Frankfurter replaced by a local stub server. One test per criterion, named `AC1_...` to `AC12_...`, using Awaitility for the asynchronous results. AC-7 runs with the stub returning errors, and AC-10 boots without notification-service.

## Demo

With Kafka and the three services running, `scripts/demo.sh` walks through the system with curl: products in JOD, an ONLINE order and its status, a WHOLESALE order of 12, a WHOLESALE order of 11 (400), two simultaneous orders for the last CAR-OUD, stock, a restock, and the Hostinger webhook sample.

```
./scripts/demo.sh
NOTIFICATION_LOG=notification.log ./scripts/demo.sh
```

Set `ORDER_URL` and `INVENTORY_URL` to point it somewhere else. If you set `NOTIFICATION_LOG` to the notification-service output file, the script ends by printing the EMAIL and ALERT lines it logged.

## Diagrams

Use cases:

![Use case diagram](docs/images/use-case-diagram.png)

Classes and design patterns:

![Class diagram](docs/images/class-diagram.png)

Place order end to end:

![Sequence diagram](docs/images/sequence-diagram.png)

## Docs

| File | Contents |
|---|---|
| [docs/01-context-and-use-cases.md](docs/01-context-and-use-cases.md) | Context, requirements, use cases, seed data, acceptance criteria |
| [docs/02-architecture.md](docs/02-architecture.md) | Service boundaries, data ownership, REST and Kafka flows, why this architecture and its trade-offs, and the code path from request to notification |
| [docs/openapi-order-service.yaml](docs/openapi-order-service.yaml) | OpenAPI spec of order-service |
| [docs/openapi-inventory-service.yaml](docs/openapi-inventory-service.yaml) | OpenAPI spec of inventory-service |
| [docs/events.md](docs/events.md) | Kafka events, topics, producers, consumers, JSON fields |
| [docs/use-case-diagram.puml](docs/use-case-diagram.puml), [docs/class-diagram.puml](docs/class-diagram.puml), [docs/sequence-diagram.puml](docs/sequence-diagram.puml) | PlantUML sources; PNG exports are in `docs/images/` |
| [docs/refactoring.md](docs/refactoring.md) | Clean Code review: what changed, before and after, what was kept |
| [docs/prompts.md](docs/prompts.md) | The prompts used to build the project |
| [CLAUDE.md](CLAUDE.md) | Project rules for Claude Code |
