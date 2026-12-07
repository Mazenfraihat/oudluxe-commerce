package com.oudluxe.order.application;

import com.oudluxe.contracts.OrderConfirmed;
import com.oudluxe.contracts.OrderRejected;
import com.oudluxe.order.TestFixtures;
import com.oudluxe.order.TestFixtures.RecordingEventPublisher;
import com.oudluxe.order.domain.Order;
import com.oudluxe.order.domain.OrderNotFoundException;
import com.oudluxe.order.domain.state.IllegalOrderTransitionException;
import com.oudluxe.order.domain.state.OrderStatus;
import com.oudluxe.order.infrastructure.InMemoryOrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OrderOutcomeServiceTest {

    private final InMemoryOrderRepository repository = new InMemoryOrderRepository();
    private final RecordingEventPublisher publisher = new RecordingEventPublisher();
    private final OrderOutcomeService service =
            new OrderOutcomeService(repository, publisher, new OrderEvents(Clock.fixed(TestFixtures.NOW, ZoneOffset.UTC)));
    private Order order;

    @BeforeEach
    void setUp() {
        order = TestFixtures.pendingOrder();
        repository.save(order);
    }

    @Test
    void confirmMovesOrderToConfirmedAndPublishesOrderConfirmed() {
        service.confirm(order.id());

        assertThat(repository.findById(order.id()).orElseThrow().status()).isEqualTo(OrderStatus.CONFIRMED);
        assertThat(publisher.events()).singleElement().isInstanceOfSatisfying(OrderConfirmed.class, event -> {
            assertThat(event.orderId()).isEqualTo(order.id());
            assertThat(event.customerEmail()).isEqualTo("layla@example.com");
        });
    }

    @Test
    void rejectMovesOrderToRejectedAndPublishesOrderRejectedWithReason() {
        service.reject(order.id(), "Insufficient stock for ROSE-TAIF");

        assertThat(repository.findById(order.id()).orElseThrow().status()).isEqualTo(OrderStatus.REJECTED);
        assertThat(publisher.events()).singleElement().isInstanceOfSatisfying(OrderRejected.class,
                event -> assertThat(event.reason()).isEqualTo("Insufficient stock for ROSE-TAIF"));
    }

    @Test
    void confirmingTwiceThrowsAndPublishesOnlyOnce() {
        service.confirm(order.id());

        assertThatThrownBy(() -> service.confirm(order.id())).isInstanceOf(IllegalOrderTransitionException.class);
        assertThat(publisher.events()).hasSize(1);
    }

    @Test
    void unknownOrderIsNotFound() {
        assertThatThrownBy(() -> service.confirm(UUID.randomUUID())).isInstanceOf(OrderNotFoundException.class);
        assertThat(publisher.events()).isEmpty();
    }
}
