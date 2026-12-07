package com.oudluxe.inventory.infrastructure;

import com.oudluxe.contracts.DomainEvent;
import com.oudluxe.contracts.OrderPlaced;
import com.oudluxe.inventory.application.StockService;
import com.oudluxe.inventory.domain.ProcessedEventStore;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class OrderEventConsumer extends AbstractEventConsumer {

    private final StockService stockService;

    public OrderEventConsumer(ProcessedEventStore processedEvents, StockService stockService) {
        super(processedEvents);
        this.stockService = stockService;
    }

    @KafkaListener(topics = "${oudluxe.topics.order-events}")
    public void onOrderEvent(DomainEvent event) {
        consume(event);
    }

    @Override
    protected void handle(DomainEvent event) {
        if (event instanceof OrderPlaced placed) {
            stockService.reserve(placed);
        }
    }
}
