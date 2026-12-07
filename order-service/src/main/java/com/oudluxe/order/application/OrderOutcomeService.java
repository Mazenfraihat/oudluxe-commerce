package com.oudluxe.order.application;

import com.oudluxe.order.domain.EventPublisher;
import com.oudluxe.order.domain.Order;
import com.oudluxe.order.domain.OrderNotFoundException;
import com.oudluxe.order.domain.OrderRepository;
import org.springframework.stereotype.Service;

import java.util.UUID;
import java.util.function.UnaryOperator;

@Service
public class OrderOutcomeService {

    private final OrderRepository orderRepository;
    private final EventPublisher eventPublisher;
    private final OrderEvents orderEvents;

    public OrderOutcomeService(OrderRepository orderRepository, EventPublisher eventPublisher, OrderEvents orderEvents) {
        this.orderRepository = orderRepository;
        this.eventPublisher = eventPublisher;
        this.orderEvents = orderEvents;
    }

    public void confirm(UUID orderId) {
        Order order = transition(orderId, Order::confirm);
        eventPublisher.publish(orderEvents.confirmed(order));
    }

    public void reject(UUID orderId, String reason) {
        Order order = transition(orderId, Order::reject);
        eventPublisher.publish(orderEvents.rejected(order, reason));
    }

    private Order transition(UUID orderId, UnaryOperator<Order> change) {
        return orderRepository.update(orderId, change).orElseThrow(() -> new OrderNotFoundException(orderId));
    }
}
