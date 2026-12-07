package com.oudluxe.order.web;

import com.oudluxe.order.domain.OrderItem;

import java.math.BigDecimal;

public record OrderItemResponse(String sku, String name, int quantity, BigDecimal unitPriceUsd, BigDecimal lineTotalUsd) {

    static OrderItemResponse from(OrderItem item) {
        return new OrderItemResponse(item.sku(), item.name(), item.quantity(),
                item.unitPrice().amount(), item.lineTotal().amount());
    }
}
