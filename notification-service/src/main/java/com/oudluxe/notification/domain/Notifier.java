package com.oudluxe.notification.domain;

import java.util.UUID;

public interface Notifier {

    void orderConfirmed(String customerEmail, UUID orderId);

    void orderRejected(String customerEmail, UUID orderId, String reason);

    void lowStock(String sku, int remaining);
}
