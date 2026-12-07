package com.oudluxe.order.application;

import com.oudluxe.order.domain.Money;

public record ListedProduct(String sku, String name, Money priceUsd, Money price) {
}
