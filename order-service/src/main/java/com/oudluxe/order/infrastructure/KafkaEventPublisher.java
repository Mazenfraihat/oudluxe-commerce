package com.oudluxe.order.infrastructure;

import com.oudluxe.contracts.DomainEvent;
import com.oudluxe.contracts.OrderConfirmed;
import com.oudluxe.contracts.OrderPlaced;
import com.oudluxe.contracts.OrderRejected;
import com.oudluxe.order.domain.EventPublisher;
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
                               @Value("${oudluxe.topics.order-events}") String topic) {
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
            case OrderPlaced placed -> placed.orderId().toString();
            case OrderConfirmed confirmed -> confirmed.orderId().toString();
            case OrderRejected rejected -> rejected.orderId().toString();
            default -> throw new IllegalArgumentException("Unsupported event " + event.getClass().getSimpleName());
        };
    }
}
