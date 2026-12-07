package com.oudluxe.notification.infrastructure;

import com.oudluxe.contracts.OrderConfirmed;
import com.oudluxe.contracts.OrderPlaced;
import com.oudluxe.contracts.DomainEvent;
import com.oudluxe.contracts.LowStock;
import com.oudluxe.contracts.OrderRejected;
import com.oudluxe.notification.TestFixtures.RecordingNotifier;
import com.oudluxe.notification.application.NotificationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static com.oudluxe.notification.TestFixtures.NOW;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class NotificationEventConsumerTest {

    private final RecordingNotifier notifier = new RecordingNotifier();
    private NotificationEventConsumer consumer;

    @BeforeEach
    void setUp() {
        consumer = new NotificationEventConsumer(new InMemoryProcessedEventStore(), new NotificationService(notifier));
    }

    @Test
    void sendsConfirmationFromTheOrderEventsListener() {
        consumer.onOrderEvent(new OrderConfirmed(UUID.randomUUID(), NOW, UUID.randomUUID(), "layla@example.com"));

        assertThat(notifier.notifications()).hasSize(1);
    }

    @Test
    void sendsRejectionFromTheOrderEventsListener() {
        consumer.onOrderEvent(new OrderRejected(UUID.randomUUID(), NOW, UUID.randomUUID(), "layla@example.com", "short"));

        assertThat(notifier.notifications()).singleElement().asString().startsWith("rejected layla@example.com");
    }

    @Test
    void sendsOwnerAlertFromTheInventoryEventsListener() {
        consumer.onInventoryEvent(new LowStock(UUID.randomUUID(), NOW, "ROSE-TAIF", 5, 5));

        assertThat(notifier.notifications()).containsExactly("lowStock ROSE-TAIF 5");
    }

    @Test
    void deliveringTheSameEventTwiceNotifiesOnce() {
        OrderConfirmed event = new OrderConfirmed(UUID.randomUUID(), NOW, UUID.randomUUID(), "layla@example.com");

        consumer.onOrderEvent(event);
        consumer.onOrderEvent(event);

        assertThat(notifier.notifications()).hasSize(1);
    }

    @Test
    void ignoresEventsNobodyNeedsToBeToldAbout() {
        consumer.onOrderEvent(new OrderPlaced(UUID.randomUUID(), NOW, UUID.randomUUID(), "a@b.co", List.of()));

        assertThat(notifier.notifications()).isEmpty();
    }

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

    @Test
    void templateMethodSkipsDuplicatesAndRetriesFailures() {
        RecordingConsumer template = new RecordingConsumer(new InMemoryProcessedEventStore());
        LowStock event = new LowStock(UUID.randomUUID(), NOW, "ROSE-TAIF", 5, 5);
        template.failing = true;

        assertThatThrownBy(() -> template.consume(event)).isInstanceOf(IllegalStateException.class);
        template.failing = false;
        template.consume(event);
        template.consume(event);

        assertThat(template.handled).containsExactly(event);
    }
}
