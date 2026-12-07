package com.oudluxe.order.domain.state;

public final class RejectedState implements OrderState {

    @Override
    public OrderStatus status() {
        return OrderStatus.REJECTED;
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
