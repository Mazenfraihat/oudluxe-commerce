package com.oudluxe.order.infrastructure;

import com.oudluxe.order.TestFixtures;
import com.oudluxe.order.TestFixtures.MutableClock;
import com.oudluxe.order.domain.CurrencyCode;
import com.oudluxe.order.domain.CurrencyConverter;
import com.oudluxe.order.domain.ExchangeRateUnavailableException;
import com.oudluxe.order.domain.PriceQuote;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

class CachingCurrencyConverterTest {

    private final MutableClock clock = new MutableClock(TestFixtures.NOW);
    private final AtomicInteger calls = new AtomicInteger();
    private volatile boolean failing;
    private CachingCurrencyConverter converter;

    @BeforeEach
    void setUp() {
        CurrencyConverter delegate = target -> {
            calls.incrementAndGet();
            if (failing) {
                throw new ExchangeRateUnavailableException("down", null);
            }
            return new PriceQuote(target, new BigDecimal("0.709"), true);
        };
        converter = new CachingCurrencyConverter(delegate, clock, Duration.ofHours(1));
    }

    @Test
    void cachesTheRateWithinOneHour() {
        converter.quote(CurrencyCode.JOD);
        clock.advance(Duration.ofMinutes(59));
        PriceQuote second = converter.quote(CurrencyCode.JOD);

        assertThat(calls).hasValue(1);
        assertThat(second.rate()).isEqualByComparingTo("0.709");
    }

    @Test
    void refetchesAfterOneHour() {
        converter.quote(CurrencyCode.JOD);
        clock.advance(Duration.ofHours(1));
        converter.quote(CurrencyCode.JOD);

        assertThat(calls).hasValue(2);
    }

    @Test
    void cachesEachCurrencySeparately() {
        converter.quote(CurrencyCode.JOD);
        converter.quote(CurrencyCode.AED);
        converter.quote(CurrencyCode.JOD);

        assertThat(calls).hasValue(2);
    }

    @Test
    void returnsUsdWithRatesUnavailableWhenDelegateFails() {
        failing = true;

        PriceQuote quote = converter.quote(CurrencyCode.JOD);

        assertThat(quote.currency()).isEqualTo(CurrencyCode.USD);
        assertThat(quote.ratesAvailable()).isFalse();
        assertThat(quote.rate()).isEqualByComparingTo("1");
    }

    @Test
    void doesNotCacheFailuresSoItRecoversWhenTheApiReturns() {
        failing = true;
        converter.quote(CurrencyCode.JOD);
        failing = false;

        PriceQuote recovered = converter.quote(CurrencyCode.JOD);

        assertThat(recovered.ratesAvailable()).isTrue();
        assertThat(recovered.currency()).isEqualTo(CurrencyCode.JOD);
        assertThat(calls).hasValue(2);
    }

    @Test
    void failsBackToUsdWhenCachedRateExpiresAndApiIsDown() {
        converter.quote(CurrencyCode.JOD);
        clock.advance(Duration.ofHours(2));
        failing = true;

        assertThat(converter.quote(CurrencyCode.JOD).ratesAvailable()).isFalse();
    }
}
