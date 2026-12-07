package com.oudluxe.order.infrastructure;

import com.oudluxe.contracts.LowStock;
import com.oudluxe.contracts.StockRejected;
import com.oudluxe.contracts.StockReserved;
import com.oudluxe.order.TestFixtures;
import com.oudluxe.order.TestFixtures.RecordingEventPublisher;
import com.oudluxe.order.application.OrderEvents;
import com.oudluxe.order.application.OrderOutcomeService;
import com.oudluxe.order.domain.Order;
import com.oudluxe.order.domain.state.OrderStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.ZoneOffset;
import java.util.UUID;

import static com.oudluxe.order.TestFixtures.NOW;
import static org.assertj.core.api.Assertions.assertThat;

class InventoryEventConsumerTest {

    private final InMemoryOrderRepository repository = new InMemoryOrderRepository();
    private final RecordingEventPublisher publisher = new RecordingEventPublisher();
    private InventoryEventConsumer consumer;
    private Order order;

    @BeforeEach
    void setUp() {
        OrderOutcomeService outcomes = new OrderOutcomeService(repository, publisher, new OrderEvents(Clock.fixed(NOW, ZoneOffset.UTC)));
        consumer = new InventoryEventConsumer(new InMemoryProcessedEventStore(), outcomes);
        order = TestFixtures.pendingOrder();
        repository.save(order);
    }

    @Test
    void stockReservedConfirmsTheOrder() {
        consumer.onInventoryEvent(new StockReserved(UUID.randomUUID(), NOW, order.id()));

        assertThat(repository.findById(order.id()).orElseThrow().status()).isEqualTo(OrderStatus.CONFIRMED);
    }

    @Test
    void stockRejectedRejectsTheOrder() {
        consumer.onInventoryEvent(new StockRejected(UUID.randomUUID(), NOW, order.id(), "short"));

        assertThat(repository.findById(order.id()).orElseThrow().status()).isEqualTo(OrderStatus.REJECTED);
    }

    @Test
    void duplicateStockReservedPublishesOrderConfirmedOnce() {
        StockReserved event = new StockReserved(UUID.randomUUID(), NOW, order.id());

        consumer.onInventoryEvent(event);
        consumer.onInventoryEvent(event);

        assertThat(publisher.events()).hasSize(1);
    }

    @Test
    void ignoresLowStockEvents() {
        consumer.onInventoryEvent(new LowStock(UUID.randomUUID(), NOW, "ROSE-TAIF", 5, 5));

        assertThat(publisher.events()).isEmpty();
        assertThat(repository.findById(order.id()).orElseThrow().status()).isEqualTo(OrderStatus.PENDING);
    }
}
