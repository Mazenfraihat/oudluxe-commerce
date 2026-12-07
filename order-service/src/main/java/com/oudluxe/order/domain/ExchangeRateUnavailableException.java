package com.oudluxe.order.domain;

public class ExchangeRateUnavailableException extends RuntimeException {

    public ExchangeRateUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
