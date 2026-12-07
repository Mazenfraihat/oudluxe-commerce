package com.oudluxe.order.domain.state;

public final class RejectedState extends TerminalState {

    @Override
    public OrderStatus status() {
        return OrderStatus.REJECTED;
    }
}
