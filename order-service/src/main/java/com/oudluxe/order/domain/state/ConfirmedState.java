package com.oudluxe.order.domain.state;

public final class ConfirmedState extends TerminalState {

    @Override
    public OrderStatus status() {
        return OrderStatus.CONFIRMED;
    }
}
