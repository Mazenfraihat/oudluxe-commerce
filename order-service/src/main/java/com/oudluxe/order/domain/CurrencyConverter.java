package com.oudluxe.order.domain;

public interface CurrencyConverter {

    PriceQuote quote(CurrencyCode target);
}
