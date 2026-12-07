package com.oudluxe.order.application;

import com.oudluxe.contracts.OrderConfirmed;
import com.oudluxe.contracts.OrderLine;
import com.oudluxe.contracts.OrderPlaced;
import com.oudluxe.contracts.OrderRejected;
import com.oudluxe.order.domain.Order;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.util.List;
import java.util.UUID;

@Component
public class OrderEvents {

    private final Clock clock;

    public OrderEvents(Clock clock) {
        this.clock = clock;
    }

    public OrderPlaced placed(Order order) {
        List<OrderLine> lines = order.items().stream()
                .map(item -> new OrderLine(item.sku(), item.quantity()))
                .toList();
        return new OrderPlaced(UUID.randomUUID(), clock.instant(), order.id(), order.customerEmail(), lines);
    }

    public OrderConfirmed confirmed(Order order) {
        return new OrderConfirmed(UUID.randomUUID(), clock.instant(), order.id(), order.customerEmail());
    }

    public OrderRejected rejected(Order order, String reason) {
        return new OrderRejected(UUID.randomUUID(), clock.instant(), order.id(), order.customerEmail(), reason);
    }
}
