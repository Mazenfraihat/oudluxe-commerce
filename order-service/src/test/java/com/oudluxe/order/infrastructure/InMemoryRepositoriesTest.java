package com.oudluxe.order.infrastructure;

import com.oudluxe.order.TestFixtures;
import com.oudluxe.order.domain.Money;
import com.oudluxe.order.domain.Order;
import com.oudluxe.order.domain.Product;
import com.oudluxe.order.domain.state.IllegalOrderTransitionException;
import com.oudluxe.order.domain.state.OrderStatus;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class InMemoryRepositoriesTest {

    @Test
    void savesAndFindsOrders() {
        InMemoryOrderRepository repository = new InMemoryOrderRepository();
        Order order = TestFixtures.pendingOrder();

        repository.save(order);

        assertThat(repository.findById(order.id())).containsSame(order);
        assertThat(repository.findById(UUID.randomUUID())).isEmpty();
    }

    @Test
    void updateReplacesTheStoredOrder() {
        InMemoryOrderRepository repository = new InMemoryOrderRepository();
        Order order = TestFixtures.pendingOrder();
        repository.save(order);

        repository.update(order.id(), Order::confirm);

        assertThat(repository.findById(order.id()).orElseThrow().status()).isEqualTo(OrderStatus.CONFIRMED);
    }

    @Test
    void failedUpdateLeavesStoredOrderUntouched() {
        InMemoryOrderRepository repository = new InMemoryOrderRepository();
        Order confirmed = TestFixtures.pendingOrder().confirm();
        repository.save(confirmed);

        assertThatThrownBy(() -> repository.update(confirmed.id(), Order::reject))
                .isInstanceOf(IllegalOrderTransitionException.class);

        assertThat(repository.findById(confirmed.id()).orElseThrow().status()).isEqualTo(OrderStatus.CONFIRMED);
    }

    @Test
    void updateOfUnknownOrderIsEmpty() {
        assertThat(new InMemoryOrderRepository().update(UUID.randomUUID(), Order::confirm)).isEmpty();
    }

    @Test
    void catalogIsSeededWithTheFourProducts() {
        InMemoryProductCatalog catalog = new InMemoryProductCatalog();

        assertThat(catalog.findAll()).extracting(Product::sku)
                .containsExactly("OUD-AMBER", "MUSK-WHITE", "ROSE-TAIF", "CAR-OUD");
        assertThat(catalog.findBySku("ROSE-TAIF").orElseThrow().priceUsd()).isEqualTo(Money.of("40.00"));
        assertThat(catalog.findBySku("NOPE")).isEmpty();
    }
}
