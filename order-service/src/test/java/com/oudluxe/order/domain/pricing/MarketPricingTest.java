package com.oudluxe.order.domain.pricing;

import com.oudluxe.order.domain.Money;
import com.oudluxe.order.domain.OrderItem;
import org.junit.jupiter.api.Test;

import java.util.List;

import static com.oudluxe.order.TestFixtures.item;
import static org.assertj.core.api.Assertions.assertThat;

class MarketPricingTest {

    private final MarketPricing pricing = new MarketPricing();

    @Test
    void appliesTenPercentBoothDiscount() {
        assertThat(pricing.price(List.of(item("OUD-AMBER", 1, "35.00")))).isEqualTo(Money.of("31.50"));
    }

    @Test
    void roundsOnceOnTheOrderTotal() {
        List<OrderItem> items = List.of(item("CAR-OUD", 3, "12.35"));

        assertThat(pricing.price(items)).isEqualTo(Money.of("33.35"));
    }
}
