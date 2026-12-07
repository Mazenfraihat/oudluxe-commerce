package com.oudluxe.inventory.domain;

public abstract class StockException extends RuntimeException {

    protected StockException(String message) {
        super(message);
    }
}
