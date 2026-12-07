package com.oudluxe.order.domain.state;

abstract class TerminalState implements OrderState {

    @Override
    public final OrderState confirm() {
        throw new IllegalOrderTransitionException(status(), "confirm");
    }

    @Override
    public final OrderState reject() {
        throw new IllegalOrderTransitionException(status(), "reject");
    }
}
