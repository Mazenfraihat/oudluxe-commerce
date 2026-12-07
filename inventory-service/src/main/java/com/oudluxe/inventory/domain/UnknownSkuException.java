package com.oudluxe.inventory.domain;

public class UnknownSkuException extends StockException {

    public UnknownSkuException(String sku) {
        super("Unknown SKU " + sku);
    }
}
