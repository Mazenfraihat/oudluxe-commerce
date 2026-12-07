package com.oudluxe.order.application;

import com.oudluxe.order.domain.CurrencyCode;

import java.util.List;

public record ProductListing(CurrencyCode currency, boolean ratesAvailable, List<ListedProduct> products) {
}
