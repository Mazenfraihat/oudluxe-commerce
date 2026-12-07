package com.oudluxe.order.application;

import com.oudluxe.contracts.OrderPlaced;
import com.oudluxe.order.TestFixtures;
import com.oudluxe.order.TestFixtures.RecordingEventPublisher;
import com.oudluxe.order.domain.Channel;
import com.oudluxe.order.domain.CurrencyCode;
import com.oudluxe.order.domain.InvalidOrderException;
import com.oudluxe.order.domain.Money;
import com.oudluxe.order.domain.Order;
import com.oudluxe.order.domain.OrderNotFoundException;
import com.oudluxe.order.domain.PriceQuote;
import com.oudluxe.order.domain.pricing.PricingStrategyFactory;
import com.oudluxe.order.domain.state.OrderStatus;
import com.oudluxe.order.infrastructure.InMemoryOrderRepository;
import com.oudluxe.order.infrastructure.InMemoryProductCatalog;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OrderServiceTest {

    private final InMemoryOrderRepository repository = new InMemoryOrderRepository();
    private final RecordingEventPublisher publisher = new RecordingEventPublisher();
    private final Clock clock = Clock.fixed(TestFixtures.NOW, java.time.ZoneOffset.UTC);
    private OrderService service;

    @BeforeEach
    void setUp() {
        service = new OrderService(new InMemoryProductCatalog(), new PricingStrategyFactory(),
                target -> target == CurrencyCode.JOD
                        ? new PriceQuote(CurrencyCode.JOD, new BigDecimal("0.709"), true)
                        : PriceQuote.usd(),
                repository, publisher, new OrderEvents(clock), clock);
    }

    private PlaceOrderCommand command(Channel channel, CurrencyCode currency, String sku, int quantity) {
        return new PlaceOrderCommand("layla@example.com", channel, currency, List.of(new PlaceOrderCommand.Line(sku, quantity)));
    }

    @Test
    void placesOnlineOrderAsPendingAtListPrice() {
        Order order = service.placeOrder(command(Channel.ONLINE, CurrencyCode.USD, "OUD-AMBER", 2));

        assertThat(order.status()).isEqualTo(OrderStatus.PENDING);
        assertThat(order.totalUsd()).isEqualTo(Money.of("70.00"));
        assertThat(repository.findById(order.id())).isPresent();
    }

    @Test
    void marketOrderGetsBoothDiscount() {
        Order order = service.placeOrder(command(Channel.MARKET, CurrencyCode.USD, "OUD-AMBER", 1));

        assertThat(order.totalUsd()).isEqualTo(Money.of("31.50"));
    }

    @Test
    void wholesaleOrderOfTwelveTotals225() {
        Order order = service.placeOrder(command(Channel.WHOLESALE, CurrencyCode.USD, "MUSK-WHITE", 12));

        assertThat(order.totalUsd()).isEqualTo(Money.of("225.00"));
    }

    @Test
    void wholesaleOrderOfElevenIsRejectedAndNothingIsSavedOrPublished() {
        assertThatThrownBy(() -> service.placeOrder(command(Channel.WHOLESALE, CurrencyCode.USD, "MUSK-WHITE", 11)))
                .isInstanceOf(InvalidOrderException.class);

        assertThat(publisher.events()).isEmpty();
    }

    @Test
    void publishesOrderPlacedWithOrderLines() {
        Order order = service.placeOrder(command(Channel.ONLINE, CurrencyCode.USD, "OUD-AMBER", 2));

        assertThat(publisher.events()).singleElement().isInstanceOfSatisfying(OrderPlaced.class, event -> {
            assertThat(event.orderId()).isEqualTo(order.id());
            assertThat(event.customerEmail()).isEqualTo("layla@example.com");
            assertThat(event.items()).singleElement().satisfies(line -> {
                assertThat(line.sku()).isEqualTo("OUD-AMBER");
                assertThat(line.quantity()).isEqualTo(2);
            });
            assertThat(event.eventId()).isNotNull();
            assertThat(event.occurredAt()).isEqualTo(TestFixtures.NOW);
        });
    }

    @Test
    void convertsTotalToRequestedCurrency() {
        Order order = service.placeOrder(command(Channel.ONLINE, CurrencyCode.JOD, "OUD-AMBER", 1));

        assertThat(order.displayTotal().currency()).isEqualTo(CurrencyCode.JOD);
        assertThat(order.displayTotal().amount()).isEqualTo(Money.of("24.82"));
        assertThat(order.displayTotal().ratesAvailable()).isTrue();
    }

    @Test
    void rejectsUnknownSku() {
        assertThatThrownBy(() -> service.placeOrder(command(Channel.ONLINE, CurrencyCode.USD, "NOPE", 1)))
                .isInstanceOf(InvalidOrderException.class)
                .hasMessage("Unknown SKU NOPE");
    }

    @Test
    void rejectsOrderWithoutItems() {
        PlaceOrderCommand empty = new PlaceOrderCommand("layla@example.com", Channel.ONLINE, CurrencyCode.USD, List.of());

        assertThatThrownBy(() -> service.placeOrder(empty)).isInstanceOf(InvalidOrderException.class);
    }

    @Test
    void getsPlacedOrderById() {
        Order order = service.placeOrder(command(Channel.ONLINE, CurrencyCode.USD, "OUD-AMBER", 1));

        assertThat(service.getOrder(order.id()).id()).isEqualTo(order.id());
    }

    @Test
    void unknownOrderIdIsNotFound() {
        assertThatThrownBy(() -> service.getOrder(UUID.randomUUID())).isInstanceOf(OrderNotFoundException.class);
    }
}
