package com.oudluxe.order.infrastructure;

import com.oudluxe.order.domain.CurrencyCode;
import com.oudluxe.order.domain.CurrencyConverter;
import com.oudluxe.order.domain.PriceQuote;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class CachingCurrencyConverter implements CurrencyConverter {

    private static final Logger log = LoggerFactory.getLogger(CachingCurrencyConverter.class);

    private final CurrencyConverter delegate;
    private final Clock clock;
    private final Duration timeToLive;
    private final Map<CurrencyCode, CachedQuote> cache = new ConcurrentHashMap<>();

    public CachingCurrencyConverter(CurrencyConverter delegate, Clock clock, Duration timeToLive) {
        this.delegate = delegate;
        this.clock = clock;
        this.timeToLive = timeToLive;
    }

    @Override
    public PriceQuote quote(CurrencyCode target) {
        Instant now = clock.instant();
        CachedQuote cached = cache.get(target);
        if (cached != null && now.isBefore(cached.expiresAt())) {
            return cached.quote();
        }
        try {
            PriceQuote fresh = delegate.quote(target);
            cache.put(target, new CachedQuote(fresh, now.plus(timeToLive)));
            return fresh;
        } catch (RuntimeException e) {
            log.warn("Exchange rate for {} unavailable, falling back to USD: {}", target, e.getMessage());
            return PriceQuote.unavailable();
        }
    }

    private record CachedQuote(PriceQuote quote, Instant expiresAt) {
    }
}
