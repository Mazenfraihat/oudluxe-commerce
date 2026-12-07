package com.oudluxe.inventory.infrastructure;

import com.oudluxe.contracts.OrderConfirmed;
import com.oudluxe.contracts.OrderPlaced;
import com.oudluxe.contracts.StockReserved;
import com.oudluxe.inventory.TestFixtures.RecordingEventPublisher;
import com.oudluxe.inventory.application.StockEvents;
import com.oudluxe.inventory.application.StockService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.ZoneOffset;
import java.util.UUID;

import static com.oudluxe.inventory.TestFixtures.NOW;
import static com.oudluxe.inventory.TestFixtures.line;
import static com.oudluxe.inventory.TestFixtures.orderPlaced;
import static org.assertj.core.api.Assertions.assertThat;

class OrderEventConsumerTest {

    private InMemoryStockRepository repository;
    private RecordingEventPublisher publisher;
    private OrderEventConsumer consumer;

    @BeforeEach
    void setUp() {
        repository = new InMemoryStockRepository();
        publisher = new RecordingEventPublisher();
        StockService service = new StockService(repository, publisher, new StockEvents(Clock.fixed(NOW, ZoneOffset.UTC)));
        consumer = new OrderEventConsumer(new InMemoryProcessedEventStore(), service);
    }

    @Test
    void reservesStockForAnOrderPlacedEvent() {
        consumer.onOrderEvent(orderPlaced(line("OUD-AMBER", 2)));

        assertThat(repository.findBySku("OUD-AMBER").orElseThrow().available()).isEqualTo(18);
    }

    @Test
    void deliveringTheSameOrderPlacedTwiceReservesOnlyOnce() {
        OrderPlaced event = orderPlaced(line("OUD-AMBER", 2));

        consumer.onOrderEvent(event);
        consumer.onOrderEvent(event);

        assertThat(repository.findBySku("OUD-AMBER").orElseThrow().available()).isEqualTo(18);
        assertThat(publisher.eventsOf(StockReserved.class)).hasSize(1);
    }

    @Test
    void ignoresOtherOrderEvents() {
        consumer.onOrderEvent(new OrderConfirmed(UUID.randomUUID(), NOW, UUID.randomUUID(), "a@b.co"));

        assertThat(publisher.events()).isEmpty();
    }
}
