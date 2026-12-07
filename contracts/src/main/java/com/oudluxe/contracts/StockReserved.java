package com.oudluxe.contracts;

import java.time.Instant;
import java.util.UUID;

public record StockReserved(UUID eventId, Instant occurredAt, UUID orderId) implements DomainEvent {
}
