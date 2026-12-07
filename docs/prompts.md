## Prompt 1 — Project setup: CLAUDE.md and context document

Create CLAUDE.md with the project rules and docs/01-context-and-use-cases.md with context, requirements, use cases, seed data, acceptance criteria, events and endpoints, then list the project tree.

## Prompt 2 — UML

Create PlantUML files in docs/:
- use-case-diagram.puml: actors Customer, Owner, Hostinger Store, Frankfurter API; use cases UC-1 to UC-8.
- class-diagram.puml: one package per service (order, inventory, notification) plus contracts. Show the main classes, ports and every design pattern from Stage 4, labeled with <<PatternName>> stereotypes.
- sequence-diagram.puml: Place order end to end: Customer -> OrderController -> OrderService -> Kafka OrderPlaced -> inventory consumer -> StockReserved -> order consumer -> CONFIRMED -> OrderConfirmed -> notification. Add an alt block for StockRejected.
Install plantuml with brew if missing and export all three to PNG in docs/images/.

## Prompt 3 — API contracts

- docs/openapi-order-service.yaml and docs/openapi-inventory-service.yaml (OpenAPI 3.0.3) for every endpoint in the context doc, with request/response schemas, examples, and error responses (400, 404) using {"code","message"}.
- docs/events.md: every Kafka event with its topic, producer, consumers, and JSON fields. Every event has eventId (UUID) and occurredAt.

## Prompt 4 — Implementation

Maven multi-module: parent pom + modules contracts, order-service, inventory-service, notification-service. Java 25, Spring Boot 4.2.x, Spring Web, Validation, Spring for Apache Kafka (use the JSON serializer/deserializer the current Spring Kafka version supports). Include the Maven wrapper (mvnw). docker-compose.yml at root: one Kafka broker in KRaft mode on localhost:9092. Declare topics order-events and inventory-events as NewTopic beans. Each service: packages web, application, domain, infrastructure; domain is plain Java. Seed data exactly as in the context doc.
Implement these 10 patterns and name classes clearly:
1 State: OrderState with PendingState, ConfirmedState, RejectedState; illegal transitions throw.
2 Strategy: PricingStrategy with RetailPricing (list price), MarketPricing (10% off), WholesalePricing (25% off, minimum 12 units else 400).
3 Factory: PricingStrategyFactory picks by channel.
4 Builder: Order.builder().
5 Adapter: FrankfurterCurrencyAdapter implements CurrencyConverter port, calling GET https://api.frankfurter.dev/v2/rates?base=USD&quotes=JOD,AED with a 2 second timeout; HostingerWebhookAdapter turns the Hostinger order JSON into a PlaceOrderCommand.
6 Observer: EventPublisher port with a Kafka implementation; @KafkaListener consumers react to events.
7 Template Method: AbstractEventConsumer.consume(): skip if eventId already processed, call handle(), record eventId.
8 Repository: OrderRepository and StockRepository ports with in-memory implementations.
9 Proxy: CachingCurrencyConverter wraps the adapter and caches rates for 1 hour using an injected Clock; on failure returns USD with ratesAvailable=false.
10 Facade: OrderService.placeOrder() validates, prices, saves, publishes.
Stock reservation must be all-or-nothing and safe under concurrent orders: reserve all items of one order inside one lock, so two orders can never both take the last unit. After reserving, publish LowStock for any SKU at or below its threshold. notification-service only logs lines like "EMAIL to <email>: Order <id> confirmed" and "ALERT owner: <sku> low stock (<n> left)". Errors return {"code","message"} via @RestControllerAdvice. Ports: 8081, 8082, 8083.

## Prompt 5 — Unit and acceptance tests

Unit tests for every pattern class: each state transition, each pricing strategy with exact totals, the factory, the builder validation, the webhook adapter, the caching proxy with a fake clock and a failing converter, the template-method duplicate skip, and a concurrency test where 2 threads reserve the last CAR-OUD and exactly one succeeds.
Acceptance tests: create an acceptance-tests module that boots the services in one JVM against spring-kafka-test EmbeddedKafka on random ports, with Frankfurter replaced by a local stub HTTP server (no internet in tests). One test per acceptance criterion, named AC1_... to AC12_..., using Awaitility for async results. AC-10 boots without notification-service. Run ./mvnw clean verify and make everything pass. Print a table of test classes with counts.

## Prompt 6 — Demo script

docker compose up -d, start the 3 services, then run a scripts/demo.sh you create with curl calls for: products in JOD, an ONLINE order, its status, a WHOLESALE order of 12, a WHOLESALE order of 11 (400), two simultaneous CAR-OUD orders, stock, a restock, and the Hostinger webhook sample. Show me the output, then stop the services and docker compose down. Commit scripts/demo.sh.

## Prompt 7 — Refactor for clean code and refactoring summary

git tag before-refactor. Review all src/main code for Clean Code smells: magic numbers, duplication across services or consumers, long methods, unclear names, classes with more than one job. Fix them without changing behavior; all tests must still pass. Create docs/refactoring.md with a table (smell, file, before, after, why it is better), 3 before/after code snippets, and anything you kept on purpose with the reason.

## Prompt 8 — README and GitHub

README.md: summary, architecture diagram in text, the 3 services and ports, tech stack, setup (prerequisites incl. Docker, docker compose up -d, how to start each service, ./mvnw clean verify), REST endpoints table, Kafka events table, Frankfurter usage and fallback, design patterns table (pattern, classes, why), testing section with counts, demo (scripts/demo.sh), embedded diagram images from docs/images, docs index, and the line "Video: TBD". No emojis.
Then: if gh is installed and logged in, run gh repo create oudluxe-commerce --public --source=. --push and push tags. Otherwise stop and tell me the exact commands to create the repo and push.
Finish with a summary: commits made, test counts, pattern-to-class list, and anything I must check by hand.

## Prompt 9 — Architecture rationale

Create docs/02-architecture.md for the distributed design:
1. Service boundaries: each service, what it owns, what it never touches.
2. Data responsibilities: which service is the source of truth for orders, stock, notifications; no shared database.
3. Communication flow: when REST is used (synchronous: client to order-service, order-service to Frankfurter) and when Kafka is used (asynchronous: between services), with the full message flow for a confirmed and a rejected order.
4. Why this architecture: independent failure (notification down does not stop orders), one source of truth for stock across channels, scaling inventory separately, and the trade-off we accept (eventual consistency: orders start PENDING).
5. How the refactored code works end to end, request to final notification.
Link it from the README Docs section. Append this prompt to docs/prompts.md as the next prompt, commit "Step 9: architecture rationale", and push.
