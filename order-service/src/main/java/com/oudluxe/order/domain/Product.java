package com.oudluxe.order.domain;

public record Product(String sku, String name, Money priceUsd) {
}
