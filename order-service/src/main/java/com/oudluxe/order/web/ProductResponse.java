package com.oudluxe.order.web;

import com.oudluxe.order.application.ListedProduct;

import java.math.BigDecimal;

public record ProductResponse(String sku, String name, BigDecimal priceUsd, BigDecimal price) {

    static ProductResponse from(ListedProduct product) {
        return new ProductResponse(product.sku(), product.name(), product.priceUsd().amount(), product.price().amount());
    }
}
