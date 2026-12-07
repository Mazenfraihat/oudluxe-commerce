package com.oudluxe.order.domain.state;

public interface OrderState {

    OrderStatus status();

    OrderState confirm();

    OrderState reject();
}
