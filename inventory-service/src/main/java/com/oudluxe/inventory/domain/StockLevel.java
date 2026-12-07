package com.oudluxe.inventory.domain;

public record StockLevel(String sku, int available, int threshold) {

    public StockLevel reserve(int quantity) {
        requirePositive(quantity);
        if (quantity > available) {
            throw new InsufficientStockException(sku, quantity, available);
        }
        return new StockLevel(sku, available - quantity, threshold);
    }

    public StockLevel restock(int quantity) {
        requirePositive(quantity);
        return new StockLevel(sku, available + quantity, threshold);
    }

    public boolean isLow() {
        return available <= threshold;
    }

    private void requirePositive(int quantity) {
        if (quantity <= 0) {
            throw new InvalidQuantityException(sku, quantity);
        }
    }
}
