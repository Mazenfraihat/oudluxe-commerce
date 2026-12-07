package com.oudluxe.order.infrastructure;

import com.oudluxe.order.domain.CurrencyCode;
import com.oudluxe.order.domain.CurrencyConverter;
import com.oudluxe.order.domain.ExchangeRateUnavailableException;
import com.oudluxe.order.domain.PriceQuote;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

public class FrankfurterCurrencyAdapter implements CurrencyConverter {

    private static final Duration TIMEOUT = Duration.ofSeconds(2);
    private static final String RATES_PATH = "/v2/rates?base=USD&quotes=" + Arrays.stream(CurrencyCode.values())
            .filter(currency -> currency != CurrencyCode.USD)
            .map(Enum::name)
            .collect(Collectors.joining(","));

    private final RestClient restClient;

    public FrankfurterCurrencyAdapter(String baseUrl) {
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(TIMEOUT).build());
        requestFactory.setReadTimeout(TIMEOUT);
        this.restClient = RestClient.builder().baseUrl(baseUrl).requestFactory(requestFactory).build();
    }

    @Override
    public PriceQuote quote(CurrencyCode target) {
        if (target == CurrencyCode.USD) {
            return PriceQuote.usd();
        }
        return new PriceQuote(target, rateFor(target), true);
    }

    private BigDecimal rateFor(CurrencyCode target) {
        try {
            List<FrankfurterRate> rates = restClient.get()
                    .uri(RATES_PATH)
                    .retrieve()
                    .body(new ParameterizedTypeReference<List<FrankfurterRate>>() {
                    });
            return rates.stream()
                    .filter(rate -> target.name().equals(rate.quote()))
                    .map(FrankfurterRate::rate)
                    .findFirst()
                    .orElseThrow(() -> new IllegalStateException("No " + target + " rate in response"));
        } catch (RuntimeException e) {
            throw new ExchangeRateUnavailableException("Frankfurter rates unavailable", e);
        }
    }
}
