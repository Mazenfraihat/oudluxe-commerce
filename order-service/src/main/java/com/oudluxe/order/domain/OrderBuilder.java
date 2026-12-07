package com.oudluxe.order.domain;

import com.oudluxe.order.domain.state.PendingState;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;

public final class OrderBuilder {

    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private UUID id = UUID.randomUUID();
    private String customerEmail;
    private Channel channel;
    private List<OrderItem> items = List.of();
    private Money totalUsd;
    private ConvertedPrice displayTotal;
    private Instant createdAt;

    OrderBuilder() {
    }

    public OrderBuilder id(UUID id) {
        this.id = id;
        return this;
    }

    public OrderBuilder customerEmail(String customerEmail) {
        this.customerEmail = customerEmail;
        return this;
    }

    public OrderBuilder channel(Channel channel) {
        this.channel = channel;
        return this;
    }

    public OrderBuilder items(List<OrderItem> items) {
        this.items = items;
        return this;
    }

    public OrderBuilder totalUsd(Money totalUsd) {
        this.totalUsd = totalUsd;
        return this;
    }

    public OrderBuilder displayTotal(ConvertedPrice displayTotal) {
        this.displayTotal = displayTotal;
        return this;
    }

    public OrderBuilder createdAt(Instant createdAt) {
        this.createdAt = createdAt;
        return this;
    }

    public Order build() {
        if (customerEmail == null || !EMAIL.matcher(customerEmail).matches()) {
            throw new InvalidOrderException("A valid customer email is required");
        }
        if (channel == null) {
            throw new InvalidOrderException("Sales channel is required");
        }
        if (items == null || items.isEmpty()) {
            throw new InvalidOrderException("Order must contain at least one item");
        }
        Objects.requireNonNull(totalUsd, "totalUsd");
        Objects.requireNonNull(displayTotal, "displayTotal");
        Objects.requireNonNull(createdAt, "createdAt");
        return new Order(id, customerEmail, channel, items, totalUsd, displayTotal, new PendingState(), createdAt);
    }
}
