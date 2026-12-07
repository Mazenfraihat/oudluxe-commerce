package com.oudluxe.order.application;

import com.oudluxe.order.domain.Channel;
import com.oudluxe.order.domain.CurrencyCode;

import java.util.List;

public record PlaceOrderCommand(String customerEmail, Channel channel, CurrencyCode currency, List<Line> lines) {

    public record Line(String sku, int quantity) {
    }
}
