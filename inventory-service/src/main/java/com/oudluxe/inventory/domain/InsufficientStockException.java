package com.oudluxe.inventory.domain;

public class InsufficientStockException extends StockException {

    public InsufficientStockException(String sku, int requested, int available) {
        super("Insufficient stock for " + sku + ": requested " + requested + ", available " + available);
    }
}
