package com.oudluxe.order.domain.state;

public final class PendingState implements OrderState {

    @Override
    public OrderStatus status() {
        return OrderStatus.PENDING;
    }

    @Override
    public OrderState confirm() {
        return new ConfirmedState();
    }

    @Override
    public OrderState reject() {
        return new RejectedState();
    }
}
