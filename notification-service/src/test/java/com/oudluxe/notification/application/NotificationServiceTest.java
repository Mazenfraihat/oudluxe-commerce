package com.oudluxe.notification.application;

import com.oudluxe.contracts.LowStock;
import com.oudluxe.contracts.OrderConfirmed;
import com.oudluxe.contracts.OrderRejected;
import com.oudluxe.notification.TestFixtures.RecordingNotifier;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static com.oudluxe.notification.TestFixtures.NOW;
import static org.assertj.core.api.Assertions.assertThat;

class NotificationServiceTest {

    private final RecordingNotifier notifier = new RecordingNotifier();
    private final NotificationService service = new NotificationService(notifier);

    @Test
    void notifiesTheCustomerOfAConfirmedOrder() {
        UUID orderId = UUID.randomUUID();

        service.orderConfirmed(new OrderConfirmed(UUID.randomUUID(), NOW, orderId, "layla@example.com"));

        assertThat(notifier.notifications()).containsExactly("confirmed layla@example.com " + orderId);
    }

    @Test
    void notifiesTheCustomerOfARejectedOrderWithTheReason() {
        UUID orderId = UUID.randomUUID();

        service.orderRejected(new OrderRejected(UUID.randomUUID(), NOW, orderId, "layla@example.com", "short"));

        assertThat(notifier.notifications()).containsExactly("rejected layla@example.com " + orderId + " short");
    }

    @Test
    void alertsTheOwnerOnLowStock() {
        service.lowStock(new LowStock(UUID.randomUUID(), NOW, "ROSE-TAIF", 5, 5));

        assertThat(notifier.notifications()).containsExactly("lowStock ROSE-TAIF 5");
    }
}
