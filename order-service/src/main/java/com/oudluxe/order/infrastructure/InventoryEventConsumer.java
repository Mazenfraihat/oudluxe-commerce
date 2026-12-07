package com.oudluxe.order.infrastructure;

import com.oudluxe.contracts.DomainEvent;
import com.oudluxe.contracts.StockRejected;
import com.oudluxe.contracts.StockReserved;
import com.oudluxe.order.application.OrderOutcomeService;
import com.oudluxe.order.domain.ProcessedEventStore;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class InventoryEventConsumer extends AbstractEventConsumer {

    private final OrderOutcomeService orderOutcomeService;

    public InventoryEventConsumer(ProcessedEventStore processedEvents, OrderOutcomeService orderOutcomeService) {
        super(processedEvents);
        this.orderOutcomeService = orderOutcomeService;
    }

    @KafkaListener(topics = "${oudluxe.topics.inventory-events}")
    public void onInventoryEvent(DomainEvent event) {
        consume(event);
    }

    @Override
    protected void handle(DomainEvent event) {
        switch (event) {
            case StockReserved reserved -> orderOutcomeService.confirm(reserved.orderId());
            case StockRejected rejected -> orderOutcomeService.reject(rejected.orderId(), rejected.reason());
            default -> {
            }
        }
    }
}
