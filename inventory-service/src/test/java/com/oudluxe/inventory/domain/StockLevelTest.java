package com.oudluxe.inventory.domain;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class StockLevelTest {

    private final StockLevel rose = new StockLevel("ROSE-TAIF", 6, 5);

    @Test
    void reserveReducesAvailableAndKeepsThreshold() {
        assertThat(rose.reserve(1)).isEqualTo(new StockLevel("ROSE-TAIF", 5, 5));
    }

    @Test
    void canReserveEverythingThatIsLeft() {
        assertThat(rose.reserve(6).available()).isZero();
    }

    @Test
    void cannotReserveMoreThanAvailable() {
        assertThatThrownBy(() -> rose.reserve(7))
                .isInstanceOf(InsufficientStockException.class)
                .hasMessage("Insufficient stock for ROSE-TAIF: requested 7, available 6");
    }

    @Test
    void cannotReserveZeroOrNegative() {
        assertThatThrownBy(() -> rose.reserve(0)).isInstanceOf(InvalidQuantityException.class);
        assertThatThrownBy(() -> rose.reserve(-3)).isInstanceOf(InvalidQuantityException.class);
    }

    @Test
    void restockAddsUnits() {
        assertThat(rose.restock(10).available()).isEqualTo(16);
    }

    @Test
    void cannotRestockZeroOrNegative() {
        assertThatThrownBy(() -> rose.restock(0)).isInstanceOf(InvalidQuantityException.class);
        assertThatThrownBy(() -> rose.restock(-1)).isInstanceOf(InvalidQuantityException.class);
    }

    @Test
    void isLowAtOrBelowThreshold() {
        assertThat(new StockLevel("X", 6, 5).isLow()).isFalse();
        assertThat(new StockLevel("X", 5, 5).isLow()).isTrue();
        assertThat(new StockLevel("X", 0, 5).isLow()).isTrue();
    }
}
