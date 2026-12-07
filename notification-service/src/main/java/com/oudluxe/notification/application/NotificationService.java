package com.oudluxe.notification.application;

import com.oudluxe.contracts.LowStock;
import com.oudluxe.contracts.OrderConfirmed;
import com.oudluxe.contracts.OrderRejected;
import com.oudluxe.notification.domain.Notifier;
import org.springframework.stereotype.Service;

@Service
public class NotificationService {

    private final Notifier notifier;

    public NotificationService(Notifier notifier) {
        this.notifier = notifier;
    }

    public void orderConfirmed(OrderConfirmed event) {
        notifier.orderConfirmed(event.customerEmail(), event.orderId());
    }

    public void orderRejected(OrderRejected event) {
        notifier.orderRejected(event.customerEmail(), event.orderId(), event.reason());
    }

    public void lowStock(LowStock event) {
        notifier.lowStock(event.sku(), event.remaining());
    }
}
