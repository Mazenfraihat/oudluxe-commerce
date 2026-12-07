package com.oudluxe.order.domain.state;

public class IllegalOrderTransitionException extends RuntimeException {

    public IllegalOrderTransitionException(OrderStatus from, String action) {
        super("Cannot " + action + " an order that is " + from);
    }
}
