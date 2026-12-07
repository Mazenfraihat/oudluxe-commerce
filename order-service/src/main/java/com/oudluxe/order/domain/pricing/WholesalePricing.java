package com.oudluxe.order.domain.pricing;

import com.oudluxe.order.domain.InvalidOrderException;
import com.oudluxe.order.domain.Money;
import com.oudluxe.order.domain.OrderItem;

import java.math.BigDecimal;
import java.util.List;

public final class WholesalePricing implements PricingStrategy {

    public static final int MINIMUM_UNITS = 12;

    private static final BigDecimal PRICE_FACTOR = new BigDecimal("0.75");

    @Override
    public Money price(List<OrderItem> items) {
        if (OrderItem.unitsIn(items) < MINIMUM_UNITS) {
            throw new InvalidOrderException("Wholesale orders require at least " + MINIMUM_UNITS + " units");
        }
        return OrderItem.totalOf(items).times(PRICE_FACTOR);
    }
}
