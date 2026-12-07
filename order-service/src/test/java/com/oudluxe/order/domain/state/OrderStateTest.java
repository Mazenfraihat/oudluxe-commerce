package com.oudluxe.order.domain.state;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OrderStateTest {

    @Test
    void pendingConfirmsToConfirmed() {
        OrderState next = new PendingState().confirm();

        assertThat(next).isInstanceOf(ConfirmedState.class);
        assertThat(next.status()).isEqualTo(OrderStatus.CONFIRMED);
    }

    @Test
    void pendingRejectsToRejected() {
        OrderState next = new PendingState().reject();

        assertThat(next).isInstanceOf(RejectedState.class);
        assertThat(next.status()).isEqualTo(OrderStatus.REJECTED);
    }

    @Test
    void pendingReportsPendingStatus() {
        assertThat(new PendingState().status()).isEqualTo(OrderStatus.PENDING);
    }

    @Test
    void confirmedCannotBeConfirmedAgain() {
        assertThatThrownBy(() -> new ConfirmedState().confirm())
                .isInstanceOf(IllegalOrderTransitionException.class)
                .hasMessage("Cannot confirm an order that is CONFIRMED");
    }

    @Test
    void confirmedCannotBeRejected() {
        assertThatThrownBy(() -> new ConfirmedState().reject())
                .isInstanceOf(IllegalOrderTransitionException.class)
                .hasMessage("Cannot reject an order that is CONFIRMED");
    }

    @Test
    void rejectedCannotBeConfirmed() {
        assertThatThrownBy(() -> new RejectedState().confirm())
                .isInstanceOf(IllegalOrderTransitionException.class)
                .hasMessage("Cannot confirm an order that is REJECTED");
    }

    @Test
    void rejectedCannotBeRejectedAgain() {
        assertThatThrownBy(() -> new RejectedState().reject())
                .isInstanceOf(IllegalOrderTransitionException.class)
                .hasMessage("Cannot reject an order that is REJECTED");
    }
}
