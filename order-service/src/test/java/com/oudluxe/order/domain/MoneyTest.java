package com.oudluxe.order.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class MoneyTest {

    @Test
    void amountAlwaysHasScaleTwo() {
        assertThat(Money.of("5").amount()).isEqualTo(new BigDecimal("5.00"));
        assertThat(Money.of("5").amount().scale()).isEqualTo(2);
    }

    @Test
    void roundsHalfUp() {
        assertThat(new Money(new BigDecimal("24.815")).amount()).isEqualTo(new BigDecimal("24.82"));
        assertThat(new Money(new BigDecimal("0.004")).amount()).isEqualTo(new BigDecimal("0.00"));
        assertThat(new Money(new BigDecimal("0.005")).amount()).isEqualTo(new BigDecimal("0.01"));
    }

    @Test
    void multipliesByQuantityAndFactor() {
        assertThat(Money.of("35.00").times(2)).isEqualTo(Money.of("70.00"));
        assertThat(Money.of("35.00").times(new BigDecimal("0.90"))).isEqualTo(Money.of("31.50"));
    }

    @Test
    void addsAmounts() {
        assertThat(Money.of("12.00").plus(Money.of("0.50"))).isEqualTo(Money.of("12.50"));
    }
}
