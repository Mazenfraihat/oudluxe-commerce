# Architecture

Oudluxe Commerce is three small services that never call each other directly. Customers and the owner talk to them over REST; the services talk to each other only through Kafka events. This document explains where the boundaries are, who owns which data, how a request flows, why the system is built this way, and what that costs.

Related: [context and requirements](01-context-and-use-cases.md), [Kafka events](events.md), [class diagram](class-diagram.puml), [refactoring review](refactoring.md).

## 1. Service boundaries

| Service | Port | Owns | Never touches |
|---|---|---|---|
| order-service | 8081 | Orders and their status; the product catalog and list prices; pricing rules per channel; currency conversion (Frankfurter adapter and its 1 hour cache); the ids of the inventory events it has processed | Stock counts, reservations or thresholds; notification delivery; any other service's memory |
| inventory-service | 8082 | Stock level and low-stock threshold per SKU; the reservation lock; the ids of the order events it has processed | Orders, prices, currencies; notification delivery. It receives the customer email inside `OrderPlaced` and ignores it |
| notification-service | 8083 | Nothing of business value; only the ids of the events it has processed | Orders and stock. It has no inbound API and never publishes an event |
| contracts | none | The six Kafka event records | Everything else: no logic, no services, no shared utilities |

The rules that keep these boundaries intact:

- A service never reads or writes another service's data. There is no shared database, no shared cache and no REST call between our own services.
- Services share no classes except the event records in `contracts`. Small helpers such as `AbstractEventConsumer` are deliberately copied into each service (see [refactoring.md](refactoring.md), "Kept on purpose").
- Inside each service the dependencies point inward: `web` and `infrastructure` depend on `application`, which depends on `domain`. `domain` is plain Java; ports (`OrderRepository`, `CurrencyConverter`, `EventPublisher`, `StockRepository`, `Notifier`) live there and `infrastructure` implements them.
- A service publishes only to its own topic: order-service to `order-events`, inventory-service to `inventory-events`. notification-service publishes nothing.

## 2. Data responsibilities

| Data | Source of truth | Everyone else |
|---|---|---|
| Orders: items, channel, totals, status (`PENDING`, `CONFIRMED`, `REJECTED`) | order-service (`OrderRepository`) | Learns about an order only from `OrderPlaced`, `OrderConfirmed` and `OrderRejected`, which carry just the fields they need |
| Stock per SKU | inventory-service (`StockRepository`) | order-service never sees a stock number; it only hears `StockReserved` or `StockRejected` |
| Product names and USD prices | order-service (`ProductCatalog`) | inventory-service knows SKUs, not prices |
| Exchange rates | Frankfurter API; order-service keeps a 1 hour copy | Nobody else needs them |
| Notifications | notification-service is the only sender, but it keeps no record of what it sent. The record of what happened is the event stream in Kafka | A restarted or newly started notification-service replays the topics from its last committed offset, so nothing is lost while it is down |

There is no database at all: each service keeps its data in memory (requirement NFR-1), so a restart loses that service's state. That is a stated scope limit of this project, not an accident.

The single source of truth for stock is deliberate. Every channel (online, market, wholesale and the Hostinger webhook) enters through order-service, and every reservation happens in inventory-service under one lock. No channel keeps its own copy of a count that could drift.

## 3. Communication flow

### REST: synchronous, request and answer

| Caller | Callee | What |
|---|---|---|
| Customer | order-service | Browse products, place an order, check order status |
| Hostinger store | order-service | `POST /api/v1/webhooks/hostinger` |
| Owner | inventory-service | List stock, restock a SKU |
| order-service | Frankfurter API | `GET /v2/rates?base=USD&quotes=JOD,AED` with a 2 second timeout, only when a non-USD price is needed and the cached rate is older than 1 hour |

REST is used where a person or an external system is waiting for an immediate answer. The one place a REST call sits on the request path of an order is the Frankfurter lookup, and it can never fail the request: on any error `CachingCurrencyConverter` returns USD with `ratesAvailable=false`.

### Kafka: asynchronous, between services

| Event | Topic | From | To |
|---|---|---|---|
| OrderPlaced | order-events | order-service | inventory-service |
| StockReserved, StockRejected | inventory-events | inventory-service | order-service |
| LowStock | inventory-events | inventory-service | notification-service |
| OrderConfirmed, OrderRejected | order-events | order-service | notification-service |

Each topic has one partition (single broker, development setup). Order events are keyed by `orderId` and `LowStock` by `sku`. A service starts reading from the earliest offset when its consumer group is new and otherwise continues from its committed offset. Offsets are committed by the listener container after the listener method returns, so delivery is at least once, and consumers make that safe by skipping any `eventId` they have already processed.

### Confirmed order (ONLINE, 2 x OUD-AMBER)

| Step | Where | What happens | Order status |
|---|---|---|---|
| 1 | Customer to order-service | `POST /api/v1/orders` | |
| 2 | order-service | Validates, prices (70.00 USD), saves the order, publishes `OrderPlaced` to `order-events`, answers `202 Accepted` | PENDING |
| 3 | inventory-service | Consumes `OrderPlaced`, reserves 2 units under the lock (stock 20 to 18), publishes `StockReserved` to `inventory-events` | PENDING |
| 4 | order-service | Consumes `StockReserved`, moves the order to confirmed, publishes `OrderConfirmed` to `order-events` | CONFIRMED |
| 5 | notification-service | Consumes `OrderConfirmed` and logs `EMAIL to <email>: Order <id> confirmed` | CONFIRMED |
| 6 | Customer to order-service | `GET /api/v1/orders/{id}` returns the final status | CONFIRMED |

If a reservation leaves a SKU at or below its threshold, inventory-service also publishes `LowStock` right after `StockReserved`, and notification-service logs `ALERT owner: <sku> low stock (<n> left)`. That path is independent of the order's own path.

### Rejected order (ONLINE, 7 x ROSE-TAIF, only 6 in stock)

| Step | Where | What happens | Order status |
|---|---|---|---|
| 1 to 2 | order-service | Same as above: priced, saved, `OrderPlaced` published, `202 Accepted` | PENDING |
| 3 | inventory-service | Consumes `OrderPlaced`, finds ROSE-TAIF short, reserves nothing (stock stays 6), publishes `StockRejected` with a reason | PENDING |
| 4 | order-service | Consumes `StockRejected`, moves the order to rejected, publishes `OrderRejected` carrying the reason | REJECTED |
| 5 | notification-service | Consumes `OrderRejected` and logs `EMAIL to <email>: Order <id> rejected (<reason>)` | REJECTED |

A rejection is all or nothing: if an order has several items and one is short, none of them is reserved.

The [sequence diagram](images/sequence-diagram.png) shows both paths side by side.

## 4. Why this architecture

**Independent failure.** Orders do not depend on notifications. order-service confirms an order as soon as it hears `StockReserved`; the `OrderConfirmed` event simply waits in Kafka until notification-service reads it. Acceptance test AC-10 boots the system without notification-service and the order is still confirmed, and a second test starts notification-service afterwards and checks that the email line for that order is logged. The same logic covers the exchange-rate API: when Frankfurter is down, prices fall back to USD and orders still work (AC-7).

**One source of truth for stock across channels.** The point of the system is that online, market and wholesale sales draw on the same physical bottles. Putting stock in one service, and reserving all items of an order inside one lock, makes it impossible for two orders to take the last unit (AC-3), whichever channel they came from. Because reservations arrive as events, inventory-service decides the outcome and order-service only records it.

**Scaling inventory separately.** Stock reservation is the part that gets busy before an event or a sale, while pricing and notifications are cheap. Because inventory-service is its own deployable unit behind a topic, it can be given more resources or moved without touching the other two, and order-service keeps accepting orders even if inventory-service is slow or restarting. Be clear about the limit today: stock lives in one process's memory behind one lock, so one instance of inventory-service is correct and several are not. Running more than one would require moving stock to a shared store and partitioning `order-events` by SKU; the topic and event design leave room for that, the code does not do it yet.

**The trade-off we accept: eventual consistency.** An order starts `PENDING`. `POST /api/v1/orders` returns `202 Accepted`, not a final answer, because the answer depends on another service reached through Kafka. The customer polls `GET /api/v1/orders/{id}` and sees `CONFIRMED` or `REJECTED` a moment later; in the demo script the first poll already shows the final status. In return there is no distributed transaction and no service waiting on another.

Other costs worth knowing about:

- There is no transactional outbox. order-service saves the order and then publishes `OrderPlaced`. If Kafka is unreachable at that moment the publish fails and the order stays `PENDING`. Fixing that needs an outbox table or a retry job, which is out of scope here.
- A failing event is handled by Spring Kafka's default error handler (retried, then logged and skipped). No dead-letter topic is configured.
- Everything in memory means a restart forgets orders, stock and the processed event ids. After a restart the processed-id set is empty, so an event redelivered from an uncommitted offset would be processed again, and a restarted order-service no longer knows the orders that inventory-service answers about. This setup is for demonstration and testing, not production.

## 5. How the refactored code works, from request to final notification

The walkthrough follows `POST /api/v1/orders` for an ONLINE order. Class names are the ones in the code after the refactor.

![Sequence diagram](images/sequence-diagram.png)

**order-service, the request**

1. `OrderController.place` receives the JSON. Bean Validation on `OrderRequest` rejects an empty `items` list, quantity below 1 and an invalid email; `ApiExceptionHandler` turns that into `400 {"code","message"}`.
2. `OrderRequest.toCommand()` produces a `PlaceOrderCommand` (currency defaults to USD). The Hostinger webhook takes the same road: `HostingerWebhookAdapter.toCommand` builds the same command as an ONLINE order and calls the same `OrderService`.
3. `OrderService.placeOrder` (the Facade) runs the steps in order:
   - looks each SKU up in `ProductCatalog`; an unknown SKU is a `400`;
   - asks `PricingStrategyFactory.forChannel` for a `PricingStrategy` (`RetailPricing`, `MarketPricing` or `WholesalePricing`) and prices the items; `WholesalePricing` throws `InvalidOrderException`, which becomes a `400`, under 12 units;
   - asks `CurrencyConverter.quote` for the requested currency. The bean is a `CachingCurrencyConverter` wrapping `FrankfurterCurrencyAdapter`; the quote is applied to the total, falling back to USD when rates are unavailable;
   - builds the order with `Order.builder()`, whose `build()` validates once more and creates it in `PendingState`;
   - saves it through the `OrderRepository` port (`InMemoryOrderRepository`);
   - publishes `OrderEvents.placed(order)` through the `EventPublisher` port. `KafkaEventPublisher` sends it to `order-events`, keyed by order id, as JSON with a type header.
4. The controller answers `202 Accepted` with a `Location` header and the order in `PENDING`.

**inventory-service, the reservation**

5. `OrderEventConsumer.onOrderEvent` receives the event from `order-events` and calls `consume`, the final method of `AbstractEventConsumer` (Template Method). It skips an `eventId` it has already processed, otherwise calls `handle`, then records the id.
6. `handle` passes an `OrderPlaced` to `StockService.reserve`. `reserveAtomically` merges repeated SKUs, then inside `underLock` it asks each `StockLevel` to `reserve` its quantity and saves all the results only if every item succeeded. If any item is short or unknown, a `StockException` is thrown before anything is saved.
7. `StockService` publishes `StockEvents.reserved` or `StockEvents.rejected` (with the reason), then a `LowStock` event for every reserved SKU at or below its threshold, through its own `KafkaEventPublisher` to `inventory-events`.

**order-service, the outcome**

8. `InventoryEventConsumer` (same template) receives the inventory event and hands `StockReserved` to `OrderOutcomeService.confirm` or `StockRejected` to `OrderOutcomeService.reject`; a `LowStock` event is ignored here.
9. The service calls `OrderRepository.update(id, Order::confirm)`. `InMemoryOrderRepository` applies the transition atomically with `computeIfPresent`. `Order.confirm` asks its `OrderState`: `PendingState.confirm` returns a `ConfirmedState`. A finished order is a `TerminalState`, so confirming or rejecting it again throws `IllegalOrderTransitionException`.
10. `OrderEvents.confirmed` or `OrderEvents.rejected` builds the event and the service publishes it to `order-events`.

**notification-service, the message**

11. `NotificationEventConsumer` listens on both topics (`onOrderEvent`, `onInventoryEvent`), uses the same duplicate check, and in `handle` maps `OrderConfirmed`, `OrderRejected` and `LowStock` to calls on `NotificationService`.
12. `NotificationService` calls the `Notifier` port; `LoggingNotifier` writes `EMAIL to <email>: Order <id> confirmed`, `EMAIL to <email>: Order <id> rejected (<reason>)` or `ALERT owner: <sku> low stock (<n> left)`.

**The customer's final check**

13. `GET /api/v1/orders/{id}` goes through `OrderController.get` to `OrderService.getOrder` and returns the order with status `CONFIRMED` or `REJECTED`. An unknown id is a `404 ORDER_NOT_FOUND`.

The whole path, with real Kafka, is exercised by `scripts/demo.sh` and, with embedded Kafka and a stubbed exchange-rate API, by the 13 acceptance tests.
