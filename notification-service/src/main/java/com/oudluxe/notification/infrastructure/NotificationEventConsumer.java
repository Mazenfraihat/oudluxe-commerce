package com.oudluxe.notification.infrastructure;

import com.oudluxe.contracts.DomainEvent;
import com.oudluxe.contracts.LowStock;
import com.oudluxe.contracts.OrderConfirmed;
import com.oudluxe.contracts.OrderRejected;
import com.oudluxe.notification.application.NotificationService;
import com.oudluxe.notification.domain.ProcessedEventStore;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class NotificationEventConsumer extends AbstractEventConsumer {

    private final NotificationService notificationService;

    public NotificationEventConsumer(ProcessedEventStore processedEvents, NotificationService notificationService) {
        super(processedEvents);
        this.notificationService = notificationService;
    }

    @KafkaListener(topics = "${oudluxe.topics.order-events}")
    public void onOrderEvent(DomainEvent event) {
        consume(event);
    }

    @KafkaListener(topics = "${oudluxe.topics.inventory-events}")
    public void onInventoryEvent(DomainEvent event) {
        consume(event);
    }

    @Override
    protected void handle(DomainEvent event) {
        switch (event) {
            case OrderConfirmed confirmed -> notificationService.orderConfirmed(confirmed);
            case OrderRejected rejected -> notificationService.orderRejected(rejected);
            case LowStock lowStock -> notificationService.lowStock(lowStock);
            default -> {
            }
        }
    }
}
