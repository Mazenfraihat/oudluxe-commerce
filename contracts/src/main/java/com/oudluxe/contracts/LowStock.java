package com.oudluxe.contracts;

import java.time.Instant;
import java.util.UUID;

public record LowStock(UUID eventId, Instant occurredAt, String sku, int remaining, int threshold) implements DomainEvent {
}
