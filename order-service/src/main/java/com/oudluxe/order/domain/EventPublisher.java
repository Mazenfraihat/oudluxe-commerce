package com.oudluxe.order.domain;

import com.oudluxe.contracts.DomainEvent;

public interface EventPublisher {

    void publish(DomainEvent event);
}
