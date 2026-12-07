package com.oudluxe.order.application;

import com.oudluxe.contracts.OrderConfirmed;
import com.oudluxe.contracts.OrderRejected;
import com.oudluxe.order.domain.EventPublisher;
import com.oudluxe.order.domain.Order;
import com.oudluxe.order.domain.OrderNotFoundException;
import com.oudluxe.order.domain.OrderRepository;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.util.UUID;
import java.util.function.UnaryOperator;

@Service
public class OrderOutcomeService {

    private final OrderRepository orderRepository;
    private final EventPublisher eventPublisher;
    private final Clock clock;

    public OrderOutcomeService(OrderRepository orderRepository, EventPublisher eventPublisher, Clock clock) {
        this.orderRepository = orderRepository;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
    }

    public void confirm(UUID orderId) {
        Order order = transition(orderId, Order::confirm);
        eventPublisher.publish(new OrderConfirmed(UUID.randomUUID(), clock.instant(), order.id(), order.customerEmail()));
    }

    public void reject(UUID orderId, String reason) {
        Order order = transition(orderId, Order::reject);
        eventPublisher.publish(new OrderRejected(UUID.randomUUID(), clock.instant(), order.id(), order.customerEmail(), reason));
    }

    private Order transition(UUID orderId, UnaryOperator<Order> change) {
        return orderRepository.update(orderId, change).orElseThrow(() -> new OrderNotFoundException(orderId));
    }
}
