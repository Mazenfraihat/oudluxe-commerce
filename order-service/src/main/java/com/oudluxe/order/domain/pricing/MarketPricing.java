package com.oudluxe.order.domain.pricing;

import com.oudluxe.order.domain.Money;
import com.oudluxe.order.domain.OrderItem;

import java.math.BigDecimal;
import java.util.List;

public final class MarketPricing implements PricingStrategy {

    private static final BigDecimal PRICE_FACTOR = new BigDecimal("0.90");

    @Override
    public Money price(List<OrderItem> items) {
        return OrderItem.totalOf(items).times(PRICE_FACTOR);
    }
}
