package com.oudluxe.order.domain;

public record ConvertedPrice(CurrencyCode currency, Money amount, boolean ratesAvailable) {
}
