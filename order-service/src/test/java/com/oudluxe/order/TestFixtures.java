package com.oudluxe.order;

import com.oudluxe.contracts.DomainEvent;
import com.oudluxe.order.domain.Channel;
import com.oudluxe.order.domain.ConvertedPrice;
import com.oudluxe.order.domain.CurrencyCode;
import com.oudluxe.order.domain.EventPublisher;
import com.oudluxe.order.domain.Money;
import com.oudluxe.order.domain.Order;
import com.oudluxe.order.domain.OrderItem;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public final class TestFixtures {

    public static final Instant NOW = Instant.parse("2026-12-06T12:00:00Z");

    private TestFixtures() {
    }

    public static OrderItem item(String sku, int quantity, String unitPrice) {
        return new OrderItem(sku, sku, quantity, Money.of(unitPrice));
    }

    public static Order pendingOrder() {
        Money total = Money.of("70.00");
        return Order.builder()
                .customerEmail("layla@example.com")
                .channel(Channel.ONLINE)
                .items(List.of(item("OUD-AMBER", 2, "35.00")))
                .totalUsd(total)
                .displayTotal(new ConvertedPrice(CurrencyCode.USD, total, true))
                .createdAt(NOW)
                .build();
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
    }

    public static final class MutableClock extends Clock {

        private Instant now;

        public MutableClock(Instant start) {
            this.now = start;
        }

        public void advance(Duration duration) {
            now = now.plus(duration);
        }

        @Override
        public ZoneOffset getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(java.time.ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }
}
