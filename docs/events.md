# Kafka Events

Events are JSON records defined in the `contracts` module. Every event has `eventId` (UUID, used for duplicate detection) and `occurredAt` (ISO-8601 UTC instant). The producer adds a Spring Kafka type header (`__TypeId__`) so each consumer deserializes into the matching contracts record. The message key keeps events of one aggregate on one partition.

| Event | Topic | Key | Producer | Consumers |
|---|---|---|---|---|
| OrderPlaced | order-events | orderId | order-service | inventory-service |
| OrderConfirmed | order-events | orderId | order-service | notification-service |
| OrderRejected | order-events | orderId | order-service | notification-service |
| StockReserved | inventory-events | orderId | inventory-service | order-service |
| StockRejected | inventory-events | orderId | inventory-service | order-service |
| LowStock | inventory-events | sku | inventory-service | notification-service |

Consumers ignore event types they do not handle on a shared topic. Each consumer records processed `eventId` values and skips an event it has already seen.

## OrderPlaced
Published when an order is accepted as PENDING.

| Field | Type | Description |
|---|---|---|
| eventId | UUID | Unique id of this event |
| occurredAt | instant | When the event was created |
| orderId | UUID | Order id |
| customerEmail | string | Customer email |
| items | array of {sku: string, quantity: integer} | Items to reserve |

```json
{
  "eventId": "0b8f5f0e-6f4c-4c3e-8f2a-2f6f6a1b7c01",
  "occurredAt": "2026-12-06T12:00:00Z",
  "orderId": "6f1b0e5e-3c0e-4b8e-9a77-4b2f6a1c2d11",
  "customerEmail": "layla@example.com",
  "items": [{ "sku": "OUD-AMBER", "quantity": 2 }]
}
```

## StockReserved
Published when every item of the order was reserved.

| Field | Type | Description |
|---|---|---|
| eventId | UUID | Unique id of this event |
| occurredAt | instant | When the event was created |
| orderId | UUID | Order whose stock was reserved |

```json
{
  "eventId": "7a1c2e90-1d5b-4f8e-b0b4-9f0f4c8d2a02",
  "occurredAt": "2026-12-06T12:00:01Z",
  "orderId": "6f1b0e5e-3c0e-4b8e-9a77-4b2f6a1c2d11"
}
```

## StockRejected
Published when any item is short or unknown. Nothing is reserved.

| Field | Type | Description |
|---|---|---|
| eventId | UUID | Unique id of this event |
| occurredAt | instant | When the event was created |
| orderId | UUID | Order that could not be reserved |
| reason | string | Human-readable cause |

```json
{
  "eventId": "c3d4e5f6-0a1b-4c2d-8e3f-4a5b6c7d8e03",
  "occurredAt": "2026-12-06T12:00:01Z",
  "orderId": "9d2c7a10-5b3e-4f6a-8c1d-0e2f3a4b5c66",
  "reason": "Insufficient stock for ROSE-TAIF: requested 7, available 6"
}
```

## LowStock
Published after a reservation for every reserved SKU whose stock is at or below its threshold.

| Field | Type | Description |
|---|---|---|
| eventId | UUID | Unique id of this event |
| occurredAt | instant | When the event was created |
| sku | string | SKU that is running low |
| remaining | integer | Units left |
| threshold | integer | Low-stock threshold of the SKU |

```json
{
  "eventId": "d4e5f6a7-1b2c-4d3e-9f40-5b6c7d8e9f04",
  "occurredAt": "2026-12-06T12:00:01Z",
  "sku": "ROSE-TAIF",
  "remaining": 5,
  "threshold": 5
}
```

## OrderConfirmed
Published after order-service moves the order from PENDING to CONFIRMED.

| Field | Type | Description |
|---|---|---|
| eventId | UUID | Unique id of this event |
| occurredAt | instant | When the event was created |
| orderId | UUID | Confirmed order |
| customerEmail | string | Where the customer notification goes |

```json
{
  "eventId": "e5f6a7b8-2c3d-4e4f-a051-6c7d8e9f0a05",
  "occurredAt": "2026-12-06T12:00:02Z",
  "orderId": "6f1b0e5e-3c0e-4b8e-9a77-4b2f6a1c2d11",
  "customerEmail": "layla@example.com"
}
```

## OrderRejected
Published after order-service moves the order from PENDING to REJECTED.

| Field | Type | Description |
|---|---|---|
| eventId | UUID | Unique id of this event |
| occurredAt | instant | When the event was created |
| orderId | UUID | Rejected order |
| customerEmail | string | Where the customer notification goes |
| reason | string | Reason copied from StockRejected |

```json
{
  "eventId": "f6a7b8c9-3d4e-4f50-b162-7d8e9f0a1b06",
  "occurredAt": "2026-12-06T12:00:02Z",
  "orderId": "9d2c7a10-5b3e-4f6a-8c1d-0e2f3a4b5c66",
  "customerEmail": "layla@example.com",
  "reason": "Insufficient stock for ROSE-TAIF: requested 7, available 6"
}
```
