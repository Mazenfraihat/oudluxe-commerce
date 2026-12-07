package com.oudluxe.notification.infrastructure;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopicsConfig {

    @Bean
    NewTopic orderEventsTopic(@Value("${oudluxe.topics.order-events}") String name) {
        return TopicBuilder.name(name).partitions(1).replicas(1).build();
    }

    @Bean
    NewTopic inventoryEventsTopic(@Value("${oudluxe.topics.inventory-events}") String name) {
        return TopicBuilder.name(name).partitions(1).replicas(1).build();
    }
}
