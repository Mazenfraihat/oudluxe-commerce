package com.oudluxe.order.domain;

import com.oudluxe.order.domain.state.OrderState;
import com.oudluxe.order.domain.state.OrderStatus;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class Order {

    private final UUID id;
    private final String customerEmail;
    private final Channel channel;
    private final List<OrderItem> items;
    private final Money totalUsd;
    private final ConvertedPrice displayTotal;
    private final OrderState state;
    private final Instant createdAt;

    Order(UUID id, String customerEmail, Channel channel, List<OrderItem> items, Money totalUsd,
          ConvertedPrice displayTotal, OrderState state, Instant createdAt) {
        this.id = id;
        this.customerEmail = customerEmail;
        this.channel = channel;
        this.items = List.copyOf(items);
        this.totalUsd = totalUsd;
        this.displayTotal = displayTotal;
        this.state = state;
        this.createdAt = createdAt;
    }

    public static OrderBuilder builder() {
        return new OrderBuilder();
    }

    public Order confirm() {
        return withState(state.confirm());
    }

    public Order reject() {
        return withState(state.reject());
    }

    public UUID id() {
        return id;
    }

    public String customerEmail() {
        return customerEmail;
    }

    public Channel channel() {
        return channel;
    }

    public List<OrderItem> items() {
        return items;
    }

    public Money totalUsd() {
        return totalUsd;
    }

    public ConvertedPrice displayTotal() {
        return displayTotal;
    }

    public OrderStatus status() {
        return state.status();
    }

    public Instant createdAt() {
        return createdAt;
    }

    private Order withState(OrderState newState) {
        return new Order(id, customerEmail, channel, items, totalUsd, displayTotal, newState, createdAt);
    }
}
