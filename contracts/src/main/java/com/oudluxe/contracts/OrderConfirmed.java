package com.oudluxe.contracts;

import java.time.Instant;
import java.util.UUID;

public record OrderConfirmed(UUID eventId, Instant occurredAt, UUID orderId, String customerEmail) implements DomainEvent {
}
