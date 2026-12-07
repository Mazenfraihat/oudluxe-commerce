package com.oudluxe.order.domain;

import com.oudluxe.order.domain.state.IllegalOrderTransitionException;
import com.oudluxe.order.domain.state.OrderStatus;
import org.junit.jupiter.api.Test;

import java.util.List;

import static com.oudluxe.order.TestFixtures.NOW;
import static com.oudluxe.order.TestFixtures.item;
import static com.oudluxe.order.TestFixtures.pendingOrder;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OrderBuilderTest {

    private OrderBuilder validBuilder() {
        Money total = Money.of("70.00");
        return Order.builder()
                .customerEmail("layla@example.com")
                .channel(Channel.ONLINE)
                .items(List.of(item("OUD-AMBER", 2, "35.00")))
                .totalUsd(total)
                .displayTotal(new ConvertedPrice(CurrencyCode.USD, total, true))
                .createdAt(NOW);
    }

    @Test
    void buildsPendingOrderWithGeneratedId() {
        Order order = validBuilder().build();

        assertThat(order.status()).isEqualTo(OrderStatus.PENDING);
        assertThat(order.id()).isNotNull();
        assertThat(order.totalUsd()).isEqualTo(Money.of("70.00"));
        assertThat(order.items()).hasSize(1);
    }

    @Test
    void rejectsMissingItems() {
        assertThatThrownBy(() -> validBuilder().items(List.of()).build())
                .isInstanceOf(InvalidOrderException.class)
                .hasMessage("Order must contain at least one item");
    }

    @Test
    void rejectsBlankEmail() {
        assertThatThrownBy(() -> validBuilder().customerEmail(" ").build())
                .isInstanceOf(InvalidOrderException.class);
    }

    @Test
    void rejectsInvalidEmail() {
        assertThatThrownBy(() -> validBuilder().customerEmail("not-an-email").build())
                .isInstanceOf(InvalidOrderException.class)
                .hasMessage("A valid customer email is required");
    }

    @Test
    void rejectsMissingChannel() {
        assertThatThrownBy(() -> validBuilder().channel(null).build())
                .isInstanceOf(InvalidOrderException.class)
                .hasMessage("Sales channel is required");
    }

    @Test
    void rejectsZeroQuantityItem() {
        assertThatThrownBy(() -> item("OUD-AMBER", 0, "35.00"))
                .isInstanceOf(InvalidOrderException.class);
    }

    @Test
    void confirmReturnsNewConfirmedOrderAndKeepsOriginalPending() {
        Order pending = pendingOrder();

        Order confirmed = pending.confirm();

        assertThat(confirmed.status()).isEqualTo(OrderStatus.CONFIRMED);
        assertThat(confirmed.id()).isEqualTo(pending.id());
        assertThat(pending.status()).isEqualTo(OrderStatus.PENDING);
    }

    @Test
    void rejectReturnsRejectedOrder() {
        assertThat(pendingOrder().reject().status()).isEqualTo(OrderStatus.REJECTED);
    }

    @Test
    void confirmedOrderCannotBeRejected() {
        Order confirmed = pendingOrder().confirm();

        assertThatThrownBy(confirmed::reject).isInstanceOf(IllegalOrderTransitionException.class);
    }
}
