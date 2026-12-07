package com.oudluxe.inventory.web;

import com.oudluxe.inventory.domain.StockLevel;

public record StockItemResponse(String sku, int available, int lowStockThreshold) {

    static StockItemResponse from(StockLevel level) {
        return new StockItemResponse(level.sku(), level.available(), level.threshold());
    }
}
