package com.oudluxe.inventory;

import com.oudluxe.contracts.DomainEvent;
import com.oudluxe.contracts.OrderLine;
import com.oudluxe.contracts.OrderPlaced;
import com.oudluxe.inventory.domain.EventPublisher;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

public final class TestFixtures {

    public static final Instant NOW = Instant.parse("2026-12-06T12:00:00Z");

    private TestFixtures() {
    }

    public static OrderPlaced orderPlaced(OrderLine... lines) {
        return new OrderPlaced(UUID.randomUUID(), NOW, UUID.randomUUID(), "layla@example.com", List.of(lines));
    }

    public static OrderLine line(String sku, int quantity) {
        return new OrderLine(sku, quantity);
    }

    public static final class RecordingEventPublisher implements EventPublisher {

        private final List<DomainEvent> events = new CopyOnWriteArrayList<>();

        @Override
        public void publish(DomainEvent event) {
            events.add(event);
        }

        public List<DomainEvent> events() {
            return events;
        }

        public <T extends DomainEvent> List<T> eventsOf(Class<T> type) {
            return events.stream().filter(type::isInstance).map(type::cast).toList();
        }
    }
}
