package com.oudluxe.order.domain.pricing;

import com.oudluxe.order.domain.InvalidOrderException;
import com.oudluxe.order.domain.Money;
import com.oudluxe.order.domain.OrderItem;
import org.junit.jupiter.api.Test;

import java.util.List;

import static com.oudluxe.order.TestFixtures.item;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class WholesalePricingTest {

    private final WholesalePricing pricing = new WholesalePricing();

    @Test
    void appliesTwentyFivePercentOffForTwelveUnits() {
        assertThat(pricing.price(List.of(item("MUSK-WHITE", 12, "25.00")))).isEqualTo(Money.of("225.00"));
    }

    @Test
    void rejectsElevenUnits() {
        assertThatThrownBy(() -> pricing.price(List.of(item("MUSK-WHITE", 11, "25.00"))))
                .isInstanceOf(InvalidOrderException.class)
                .hasMessage("Wholesale orders require at least 12 units");
    }

    @Test
    void countsUnitsAcrossAllLines() {
        List<OrderItem> items = List.of(item("MUSK-WHITE", 6, "25.00"), item("OUD-AMBER", 6, "35.00"));

        assertThat(pricing.price(items)).isEqualTo(Money.of("270.00"));
    }
}
