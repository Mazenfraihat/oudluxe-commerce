package com.oudluxe.contracts;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record OrderPlaced(UUID eventId, Instant occurredAt, UUID orderId, String customerEmail, List<OrderLine> items) implements DomainEvent {
}
