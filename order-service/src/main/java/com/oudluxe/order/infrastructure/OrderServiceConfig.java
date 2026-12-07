package com.oudluxe.order.infrastructure;

import com.oudluxe.order.domain.CurrencyConverter;
import com.oudluxe.order.domain.pricing.PricingStrategyFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.Duration;

@Configuration
public class OrderServiceConfig {

    private static final Duration RATE_CACHE_TTL = Duration.ofHours(1);

    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    PricingStrategyFactory pricingStrategyFactory() {
        return new PricingStrategyFactory();
    }

    @Bean
    CurrencyConverter currencyConverter(Clock clock, @Value("${oudluxe.frankfurter.base-url}") String baseUrl) {
        return new CachingCurrencyConverter(new FrankfurterCurrencyAdapter(baseUrl), clock, RATE_CACHE_TTL);
    }
}
