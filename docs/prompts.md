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
