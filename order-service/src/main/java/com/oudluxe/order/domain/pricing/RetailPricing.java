package com.oudluxe.order.domain.pricing;

import com.oudluxe.order.domain.Money;
import com.oudluxe.order.domain.OrderItem;

import java.util.List;

public final class RetailPricing implements PricingStrategy {

    @Override
    public Money price(List<OrderItem> items) {
        return OrderItem.totalOf(items);
    }
}
