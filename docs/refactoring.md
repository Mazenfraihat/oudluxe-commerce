# Refactoring Summary

The refactor was a review of every file under `src/main` for Clean Code smells: magic numbers, duplication across services or consumers, long methods, unclear names and classes with more than one job. The code before the refactor is tagged `before-refactor`, so `git diff before-refactor` shows every change. No behavior changed: `./mvnw clean verify` passes with the same 154 tests before and after (93 order-service, 36 inventory-service, 12 notification-service, 13 acceptance). Tests were edited only where a constructor changed.

The review found no long methods (the longest method in `src/main` is 16 lines, `FrankfurterCurrencyAdapter.rateFor`) and no unnamed business numbers (the 12-unit minimum and the 0.90 and 0.75 price factors were already named constants). The smells below are the ones it did find.

## Changes

| # | Smell | File | Before | After | Why it is better |
|---|---|---|---|---|---|
| 1 | Duplication | `ConfirmedState`, `RejectedState` | Both classes had identical `confirm()` and `reject()` bodies that threw `IllegalOrderTransitionException`, differing only in the status | New package-private `TerminalState` holds the two throwing methods (final); each state only declares its `status()` | One place defines "a finished order cannot change". A third terminal state costs three lines |
| 2 | Duplication, and a class with two jobs | `OrderService`, `OrderOutcomeService` | Three sites each wrote `new X(UUID.randomUUID(), clock.instant(), ...)`; `OrderService` also held a private `orderPlacedFor` event mapper and both services needed a `Clock` only for events | New `OrderEvents` component builds `OrderPlaced`, `OrderConfirmed` and `OrderRejected`; the services publish what it returns and no longer touch `UUID` or `Clock` for events | Event identity and timestamps are generated in one place; the services read as orchestration only |
| 3 | Duplication, and a class with two jobs | `StockService` | Three sites each wrote `new StockReserved/StockRejected/LowStock(UUID.randomUUID(), clock.instant(), ...)` | New `StockEvents` component, same shape as `OrderEvents` | Same as above; `StockService` no longer depends on `Clock` |
| 4 | Duplication | `StockService` | `restock` and `reserveAtomically` each repeated `lock.lock(); try { ... } finally { lock.unlock(); }` | One private `underLock(Supplier<T>)` helper wraps both critical sections | The locking rule exists once, so a future operation cannot forget the `finally` |
| 5 | Controller depending on another controller | `OrderController`, `HostingerWebhookController` | The webhook controller called `OrderController.accepted(...)`, a static method of a sibling controller | The 202-with-Location response moved to a small `OrderResponses` helper used by both | Controllers no longer know about each other |
| 6 | Magic string | `FrankfurterCurrencyAdapter` | `"/v2/rates?base=USD&quotes=JOD,AED"`: the currency list was a literal that duplicates the `CurrencyCode` enum | The quotes list is derived from `CurrencyCode` (everything except USD) and produces the same URL | Adding a currency to the enum changes the request with no second edit |
| 7 | Magic numbers | `KafkaTopicsConfig` (3 services) | `TopicBuilder.name(name).partitions(1).replicas(1)` | Named constants `PARTITIONS` and `REPLICAS` | The single-broker assumption is named and easy to find |

## Before and after

### 1. Terminal states

Before, in both `ConfirmedState` and `RejectedState`:

```java
public final class ConfirmedState implements OrderState {

    @Override
    public OrderStatus status() {
        return OrderStatus.CONFIRMED;
    }

    @Override
    public OrderState confirm() {
        throw new IllegalOrderTransitionException(status(), "confirm");
    }

    @Override
    public OrderState reject() {
        throw new IllegalOrderTransitionException(status(), "reject");
    }
}
```

After:

```java
abstract class TerminalState implements OrderState {

    @Override
    public final OrderState confirm() {
        throw new IllegalOrderTransitionException(status(), "confirm");
    }

    @Override
    public final OrderState reject() {
        throw new IllegalOrderTransitionException(status(), "reject");
    }
}

public final class ConfirmedState extends TerminalState {

    @Override
    public OrderStatus status() {
        return OrderStatus.CONFIRMED;
    }
}
```

### 2. Event construction in the services

Before, in `OrderOutcomeService` (and the same pattern in `OrderService` and `StockService`):

```java
public void confirm(UUID orderId) {
    Order order = transition(orderId, Order::confirm);
    eventPublisher.publish(new OrderConfirmed(UUID.randomUUID(), clock.instant(), order.id(), order.customerEmail()));
}

public void reject(UUID orderId, String reason) {
    Order order = transition(orderId, Order::reject);
    eventPublisher.publish(new OrderRejected(UUID.randomUUID(), clock.instant(), order.id(), order.customerEmail(), reason));
}
```

After:

```java
public void confirm(UUID orderId) {
    Order order = transition(orderId, Order::confirm);
    eventPublisher.publish(orderEvents.confirmed(order));
}

public void reject(UUID orderId, String reason) {
    Order order = transition(orderId, Order::reject);
    eventPublisher.publish(orderEvents.rejected(order, reason));
}
```

with the identity and timestamp logic in one class:

```java
@Component
public class OrderEvents {

    public OrderConfirmed confirmed(Order order) {
        return new OrderConfirmed(UUID.randomUUID(), clock.instant(), order.id(), order.customerEmail());
    }
    ...
}
```

### 3. Locking in StockService

Before:

```java
public StockLevel restock(String sku, int quantity) {
    lock.lock();
    try {
        StockLevel restocked = find(sku).restock(quantity);
        repository.save(restocked);
        return restocked;
    } finally {
        lock.unlock();
    }
}

private List<StockLevel> reserveAtomically(List<OrderLine> lines) {
    Map<String, Integer> requested = quantitiesBySku(lines);
    lock.lock();
    try {
        List<StockLevel> updated = new ArrayList<>();
        requested.forEach((sku, quantity) -> updated.add(find(sku).reserve(quantity)));
        updated.forEach(repository::save);
        return updated;
    } finally {
        lock.unlock();
    }
}
```

After:

```java
public StockLevel restock(String sku, int quantity) {
    return underLock(() -> {
        StockLevel restocked = find(sku).restock(quantity);
        repository.save(restocked);
        return restocked;
    });
}

private List<StockLevel> reserveAtomically(List<OrderLine> lines) {
    Map<String, Integer> requested = quantitiesBySku(lines);
    return underLock(() -> {
        List<StockLevel> updated = new ArrayList<>();
        requested.forEach((sku, quantity) -> updated.add(find(sku).reserve(quantity)));
        updated.forEach(repository::save);
        return updated;
    });
}

private <T> T underLock(Supplier<T> action) {
    lock.lock();
    try {
        return action.get();
    } finally {
        lock.unlock();
    }
}
```

The concurrency tests were re-verified after this change: with the lock removed from `underLock`, `twoThreadsReservingTheLastCarOudLeaveExactlyOneWinner` and `manyConcurrentOrdersNeverOversellAndNeverReserveHalfAnOrder` fail; with it they pass.

## Kept on purpose

| What | Where | Why it stays |
|---|---|---|
| Identical infrastructure classes in every service | `AbstractEventConsumer` (3 copies), `InMemoryProcessedEventStore` (3), `ProcessedEventStore` port (3), `KafkaTopicsConfig` (3), `KafkaEventPublisher` (2), `ApiError` and `ApiExceptionHandler` (2) | This is duplication across services, and it is the price of independence. The project rule is that services never share classes except event records in `contracts`. Moving these into a shared module would couple the services' release and deployment and would put behavior in `contracts`. Each copy is small, and a change to one is a deliberate decision for that service |
| `PlaceOrderCommand.Line` next to `contracts.OrderLine` | order-service application | They look alike but belong to different contracts: one is the internal command, the other the wire format. Merging them would make the REST and application layers depend on the event schema |
| `InMemoryStockRepository` uses `synchronized` and `StockService` also takes a lock | inventory-service | They protect different things. The repository keeps its own map consistent; the service lock makes check-then-reserve across several SKUs atomic, which a per-call `synchronized` cannot do |
| Rate cache keyed per currency in `CachingCurrencyConverter` | order-service infrastructure | One HTTP call per currency per hour is negligible, and it keeps the `CurrencyConverter` port small (`quote(target)`) instead of exposing a raw rates map |
| Broad `catch (RuntimeException)` in `CachingCurrencyConverter` | order-service infrastructure | The requirement is "on any failure return USD with `ratesAvailable=false`". Narrowing the catch would let an unexpected exception turn a product listing into a 500 |
| `OrderService.createdAt` read from the clock separately from the event timestamp | order-service application | The order's creation time and the event's occurrence time are two facts, and a few microseconds apart is accurate. Forcing them equal would couple the order model to the event factory |
| Unbounded `InMemoryProcessedEventStore` | all services | Everything is in memory by design (NFR-1); a real deployment would use a store with expiry, which is outside the scope of this project |
| `AbstractEventConsumer.consume` records the id only after `handle` succeeds | all services | Deliberate: a failed event is retried instead of being silently marked as done. The test `doesNotRecordAnEventWhoseHandlingFailedSoItCanBeRetried` pins this down |
| `StockService.reserve` uses a `try`/`catch` with an early `return` | inventory-service | An alternative result type would add a class for one call site. The method is 11 lines and the flow is plain |
| No `web` package in notification-service | notification-service | The service has no inbound HTTP API in the requirements; it only consumes events. An empty or invented controller would add an endpoint that no document describes |
