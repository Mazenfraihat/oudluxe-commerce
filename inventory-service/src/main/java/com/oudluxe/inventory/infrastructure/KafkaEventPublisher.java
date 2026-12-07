package com.oudluxe.inventory.infrastructure;

import com.oudluxe.contracts.DomainEvent;
import com.oudluxe.contracts.LowStock;
import com.oudluxe.contracts.StockRejected;
import com.oudluxe.contracts.StockReserved;
import com.oudluxe.inventory.domain.EventPublisher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class KafkaEventPublisher implements EventPublisher {

    private static final Logger log = LoggerFactory.getLogger(KafkaEventPublisher.class);

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final String topic;

    public KafkaEventPublisher(KafkaTemplate<String, Object> kafkaTemplate,
                               @Value("${oudluxe.topics.inventory-events}") String topic) {
        this.kafkaTemplate = kafkaTemplate;
        this.topic = topic;
    }

    @Override
    public void publish(DomainEvent event) {
        kafkaTemplate.send(topic, keyOf(event), event).whenComplete((result, failure) -> {
            if (failure != null) {
                log.error("Failed to publish {} {}", event.getClass().getSimpleName(), event.eventId(), failure);
            }
        });
    }

    private String keyOf(DomainEvent event) {
        return switch (event) {
            case StockReserved reserved -> reserved.orderId().toString();
            case StockRejected rejected -> rejected.orderId().toString();
            case LowStock lowStock -> lowStock.sku();
            default -> throw new IllegalArgumentException("Unsupported event " + event.getClass().getSimpleName());
        };
    }
}
