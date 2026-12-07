package com.oudluxe.contracts;

import java.time.Instant;
import java.util.UUID;

public record OrderRejected(UUID eventId, Instant occurredAt, UUID orderId, String customerEmail, String reason) implements DomainEvent {
}
