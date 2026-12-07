package com.oudluxe.order.domain.pricing;

import com.oudluxe.order.domain.Money;
import org.junit.jupiter.api.Test;

import java.util.List;

import static com.oudluxe.order.TestFixtures.item;
import static org.assertj.core.api.Assertions.assertThat;

class RetailPricingTest {

    private final RetailPricing pricing = new RetailPricing();

    @Test
    void chargesListPrice() {
        assertThat(pricing.price(List.of(item("OUD-AMBER", 2, "35.00")))).isEqualTo(Money.of("70.00"));
    }

    @Test
    void sumsAllLines() {
        List<com.oudluxe.order.domain.OrderItem> items = List.of(item("OUD-AMBER", 1, "35.00"), item("CAR-OUD", 3, "12.00"));

        assertThat(pricing.price(items)).isEqualTo(Money.of("71.00"));
    }
}
