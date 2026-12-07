package com.oudluxe.order.domain;

import java.util.List;

public record OrderItem(String sku, String name, int quantity, Money unitPrice) {

    public OrderItem {
        if (quantity <= 0) {
            throw new InvalidOrderException("Quantity must be positive for SKU " + sku);
        }
    }

    public Money lineTotal() {
        return unitPrice.times(quantity);
    }

    public static Money totalOf(List<OrderItem> items) {
        return items.stream().map(OrderItem::lineTotal).reduce(Money.ZERO, Money::plus);
    }

    public static int unitsIn(List<OrderItem> items) {
        return items.stream().mapToInt(OrderItem::quantity).sum();
    }
}
