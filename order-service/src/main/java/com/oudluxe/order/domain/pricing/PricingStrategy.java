package com.oudluxe.order.domain.pricing;

import com.oudluxe.order.domain.Money;
import com.oudluxe.order.domain.OrderItem;

import java.util.List;

public interface PricingStrategy {

    Money price(List<OrderItem> items);
}
