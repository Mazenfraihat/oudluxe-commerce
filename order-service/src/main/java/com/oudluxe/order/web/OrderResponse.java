package com.oudluxe.order.web;

import com.oudluxe.order.domain.Channel;
import com.oudluxe.order.domain.CurrencyCode;
import com.oudluxe.order.domain.Order;
import com.oudluxe.order.domain.state.OrderStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record OrderResponse(
        UUID id,
        OrderStatus status,
        Channel channel,
        String customerEmail,
        List<OrderItemResponse> items,
        BigDecimal totalUsd,
        CurrencyCode currency,
        BigDecimal total,
        boolean ratesAvailable,
        Instant createdAt) {

    public static OrderResponse from(Order order) {
        return new OrderResponse(
                order.id(),
                order.status(),
                order.channel(),
                order.customerEmail(),
                order.items().stream().map(OrderItemResponse::from).toList(),
                order.totalUsd().amount(),
                order.displayTotal().currency(),
                order.displayTotal().amount().amount(),
                order.displayTotal().ratesAvailable(),
                order.createdAt());
    }
}
