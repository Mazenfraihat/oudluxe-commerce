# Oudluxe Commerce — Context, Requirements, Use Cases

## Context
Oudluxe sells fragrance oils through three channels: the online store, market and event booths, and wholesale to retail partners. All three channels sell from the same physical stock. When channels update stock separately, the same bottle can be sold twice (overselling), wholesale prices are calculated by hand, and low stock is noticed too late before an event.

Oudluxe Commerce is a distributed backend made of three independent services that communicate with REST and Kafka events. It takes orders from every channel, reserves stock safely so a bottle is never sold twice, prices each order by channel, shows prices in USD, JOD and AED using a public exchange-rate API, and alerts the owner when a scent runs low. Each service owns its own data and can fail without stopping the others.

## Services
| Service | Port | Owns | Responsibility |
|---|---|---|---|
| order-service | 8081 | Orders | Public REST API, pricing, currency conversion, order status |
| inventory-service | 8082 | Stock per SKU | Reserve and release stock, restock, low-stock detection |
| notification-service | 8083 | Nothing | Sends customer and owner notifications (logged) |

Kafka carries events between services. The public API is Frankfurter (https://api.frankfurter.dev/v2), free and keyless.

## Requirements
Functional
- FR-1 List products with prices in USD, JOD or AED.
- FR-2 Accept an order with items, a sales channel (ONLINE, MARKET, WHOLESALE) and customer email.
- FR-3 Price each order by channel: ONLINE list price, MARKET 10% booth discount, WHOLESALE 25% off with a minimum of 12 units.
- FR-4 Reserve stock for every item of an order, all or nothing.
- FR-5 Never sell more units than are in stock, even when orders arrive at the same time.
- FR-6 Confirm an order when stock is reserved, reject it when any item is short.
- FR-7 Let a customer check an order's status by id.
- FR-8 Raise a low-stock alert when a SKU falls below its threshold.
- FR-9 Let the owner restock a SKU.
- FR-10 Notify the customer when an order is confirmed or rejected, and the owner on low stock.
- FR-11 Accept an order sent in the Hostinger Ecommerce webhook format.

Non-functional
- NFR-1 Three independently runnable Spring Boot services; each owns its data, kept in memory.
- NFR-2 Services communicate only through REST and Kafka, never shared memory or a shared database.
- NFR-3 If the exchange-rate API is down, prices fall back to USD and orders still work.
- NFR-4 If notification-service is down, orders are still confirmed; notifications are delivered when it returns.
- NFR-5 Consuming the same event twice has no extra effect (idempotent consumers).
- NFR-6 Every acceptance criterion has an automated test.

## Actors
- Customer: browses products, places orders, checks status.
- Owner (admin): restocks SKUs, receives low-stock alerts.
- Hostinger store: external system that sends orders by webhook.
- Frankfurter API: external system that provides exchange rates.

## Use cases
UC-1 Browse products
Customer requests products in a currency. order-service returns each product with its USD price converted to the requested currency. Alternate: rates unavailable, prices returned in USD with a flag.

UC-2 Place order
Customer sends items, channel and email. order-service validates, prices by channel, saves the order as PENDING and publishes OrderPlaced. Returns 202 with the order id. Alternate: invalid input or wholesale under 12 units, 400.

UC-3 Reserve stock (system)
inventory-service consumes OrderPlaced and reserves every item atomically. All available: publishes StockReserved. Any short: reserves nothing, publishes StockRejected. A duplicate event is ignored.

UC-4 Confirm or reject order (system)
order-service consumes StockReserved or StockRejected and moves the order to CONFIRMED or REJECTED. Publishes OrderConfirmed or OrderRejected.

UC-5 Check order status
Customer requests an order by id and receives its status, items, totals and currency. Alternate: unknown id, 404.

UC-6 Low-stock alert
After a reservation, inventory-service publishes LowStock for any SKU at or below its threshold. notification-service notifies the owner.

UC-7 Restock
Owner adds units to a SKU on inventory-service. Alternate: unknown SKU, 404; quantity not positive, 400.

UC-8 Receive Hostinger order
Hostinger sends an order-created webhook. order-service adapts it into a normal order and continues as UC-2.

## Seed data (placeholders, replace with real products)
| SKU | Name | USD price | Stock | Low-stock threshold |
|---|---|---|---|---|
| OUD-AMBER | Amber Oud | 35.00 | 20 | 5 |
| MUSK-WHITE | White Musk | 25.00 | 15 | 5 |
| ROSE-TAIF | Taif Rose | 40.00 | 6 | 5 |
| CAR-OUD | Oud Car Scent | 12.00 | 1 | 1 |

## Acceptance criteria
- AC-1 An ONLINE order for 2 OUD-AMBER becomes CONFIRMED and OUD-AMBER stock drops from 20 to 18.
- AC-2 An order for 7 ROSE-TAIF becomes REJECTED and ROSE-TAIF stock stays 6.
- AC-3 Two orders for the last CAR-OUD arrive at the same time: exactly one is CONFIRMED and one REJECTED; stock ends at 0.
- AC-4 A WHOLESALE order for 12 MUSK-WHITE totals 225.00 USD (25% off 300.00). A WHOLESALE order for 11 units returns 400.
- AC-5 A MARKET order for 1 OUD-AMBER totals 31.50 USD.
- AC-6 GET /products?currency=JOD returns prices converted with the current rate.
- AC-7 With the exchange-rate API down, GET /products?currency=JOD returns USD prices and orders still succeed.
- AC-8 Delivering the same OrderPlaced event twice reserves stock only once.
- AC-9 An order that leaves ROSE-TAIF at 5 or less publishes LowStock and the owner is notified.
- AC-10 With notification-service stopped, an order is still CONFIRMED.
- AC-11 A Hostinger webhook payload creates an order that is processed like any other.
- AC-12 An order with no items, quantity 0 or an invalid email returns 400.

## Events (Kafka)
| Event | Topic | Producer | Consumers |
|---|---|---|---|
| OrderPlaced | order-events | order-service | inventory-service |
| StockReserved | inventory-events | inventory-service | order-service |
| StockRejected | inventory-events | inventory-service | order-service |
| LowStock | inventory-events | inventory-service | notification-service |
| OrderConfirmed | order-events | order-service | notification-service |
| OrderRejected | order-events | order-service | notification-service |

Every event carries an eventId (UUID) used for duplicate detection.

## REST endpoints
order-service (8081)
- GET /api/v1/products?currency=USD|JOD|AED
- POST /api/v1/orders
- GET /api/v1/orders/{id}
- POST /api/v1/webhooks/hostinger

inventory-service (8082)
- GET /api/v1/stock
- POST /api/v1/stock/{sku}/restock

## External API
Frankfurter v2, no key: GET https://api.frankfurter.dev/v2/rates?base=USD&quotes=JOD,AED
Response: [{"date":"2026-12-06","base":"USD","quote":"AED","rate":3.6725},{"date":"2026-12-06","base":"USD","quote":"JOD","rate":0.709}]

## Out of scope
Payments, real email delivery, a database, authentication, a user interface, live connection to the Hostinger store.
