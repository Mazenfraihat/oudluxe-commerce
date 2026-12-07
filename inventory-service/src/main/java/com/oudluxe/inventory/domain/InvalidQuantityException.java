package com.oudluxe.inventory.domain;

public class InvalidQuantityException extends StockException {

    public InvalidQuantityException(String sku, int quantity) {
        super("Quantity must be positive for " + sku + ": " + quantity);
    }
}
