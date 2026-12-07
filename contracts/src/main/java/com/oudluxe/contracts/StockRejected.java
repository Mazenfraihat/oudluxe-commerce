package com.oudluxe.contracts;

import java.time.Instant;
import java.util.UUID;

public record StockRejected(UUID eventId, Instant occurredAt, UUID orderId, String reason) implements DomainEvent {
}
