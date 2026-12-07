package com.oudluxe.order.web;

import com.oudluxe.order.application.ProductListing;
import com.oudluxe.order.domain.CurrencyCode;

import java.util.List;

public record ProductListResponse(CurrencyCode currency, boolean ratesAvailable, List<ProductResponse> products) {

    static ProductListResponse from(ProductListing listing) {
        return new ProductListResponse(listing.currency(), listing.ratesAvailable(),
                listing.products().stream().map(ProductResponse::from).toList());
    }
}
