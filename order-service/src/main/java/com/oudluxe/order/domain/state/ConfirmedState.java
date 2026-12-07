package com.oudluxe.order.domain.state;

public final class ConfirmedState implements OrderState {

    @Override
    public OrderStatus status() {
        return OrderStatus.CONFIRMED;
    }

    @Override
    public OrderState confirm() {
        throw new IllegalOrderTransitionException(status(), "confirm");
    }

    @Override
    public OrderState reject() {
        throw new IllegalOrderTransitionException(status(), "reject");
    }
}
