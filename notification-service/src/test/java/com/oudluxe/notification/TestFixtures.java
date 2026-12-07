package com.oudluxe.notification;

import com.oudluxe.notification.domain.Notifier;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class TestFixtures {

    public static final Instant NOW = Instant.parse("2026-12-06T12:00:00Z");

    private TestFixtures() {
    }

    public static final class RecordingNotifier implements Notifier {

        private final List<String> notifications = new ArrayList<>();

        @Override
        public void orderConfirmed(String customerEmail, UUID orderId) {
            notifications.add("confirmed " + customerEmail + " " + orderId);
        }

        @Override
        public void orderRejected(String customerEmail, UUID orderId, String reason) {
            notifications.add("rejected " + customerEmail + " " + orderId + " " + reason);
        }

        @Override
        public void lowStock(String sku, int remaining) {
            notifications.add("lowStock " + sku + " " + remaining);
        }

        public List<String> notifications() {
            return notifications;
        }
    }
}
