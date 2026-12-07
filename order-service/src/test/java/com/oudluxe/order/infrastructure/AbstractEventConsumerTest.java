package com.oudluxe.order.infrastructure;

import com.oudluxe.contracts.DomainEvent;
import com.oudluxe.contracts.StockReserved;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static com.oudluxe.order.TestFixtures.NOW;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AbstractEventConsumerTest {

    private final InMemoryProcessedEventStore store = new InMemoryProcessedEventStore();

    private static final class RecordingConsumer extends AbstractEventConsumer {

        private final List<DomainEvent> handled = new ArrayList<>();
        private boolean failing;

        RecordingConsumer(InMemoryProcessedEventStore store) {
            super(store);
        }

        @Override
        protected void handle(DomainEvent event) {
            if (failing) {
                throw new IllegalStateException("boom");
            }
            handled.add(event);
        }
    }

    private StockReserved event() {
        return new StockReserved(UUID.randomUUID(), NOW, UUID.randomUUID());
    }

    @Test
    void handlesAnEventAndRecordsItsId() {
        RecordingConsumer consumer = new RecordingConsumer(store);
        StockReserved event = event();

        consumer.consume(event);

        assertThat(consumer.handled).containsExactly(event);
        assertThat(store.contains(event.eventId())).isTrue();
    }

    @Test
    void skipsAnEventWhoseIdWasAlreadyProcessed() {
        RecordingConsumer consumer = new RecordingConsumer(store);
        StockReserved event = event();

        consumer.consume(event);
        consumer.consume(event);

        assertThat(consumer.handled).hasSize(1);
    }

    @Test
    void handlesDifferentEventsWithDifferentIds() {
        RecordingConsumer consumer = new RecordingConsumer(store);

        consumer.consume(event());
        consumer.consume(event());

        assertThat(consumer.handled).hasSize(2);
    }

    @Test
    void doesNotRecordAnEventWhoseHandlingFailedSoItCanBeRetried() {
        RecordingConsumer consumer = new RecordingConsumer(store);
        StockReserved event = event();
        consumer.failing = true;

        assertThatThrownBy(() -> consumer.consume(event)).isInstanceOf(IllegalStateException.class);
        consumer.failing = false;
        consumer.consume(event);

        assertThat(consumer.handled).containsExactly(event);
    }
}
