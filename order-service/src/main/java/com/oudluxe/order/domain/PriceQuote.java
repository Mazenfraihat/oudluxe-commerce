package com.oudluxe.order.domain;

import java.math.BigDecimal;

public record PriceQuote(CurrencyCode currency, BigDecimal rate, boolean ratesAvailable) {

    public static PriceQuote usd() {
        return new PriceQuote(CurrencyCode.USD, BigDecimal.ONE, true);
    }

    public static PriceQuote unavailable() {
        return new PriceQuote(CurrencyCode.USD, BigDecimal.ONE, false);
    }

    public ConvertedPrice apply(Money usd) {
        return new ConvertedPrice(currency, usd.times(rate), ratesAvailable);
    }
}
