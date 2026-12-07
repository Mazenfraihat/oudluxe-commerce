package com.oudluxe.order.infrastructure;

import com.oudluxe.order.domain.CurrencyCode;
import com.oudluxe.order.domain.ExchangeRateUnavailableException;
import com.oudluxe.order.domain.PriceQuote;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FrankfurterCurrencyAdapterTest {

    private static final String RATES = """
            [{"date":"2026-12-06","base":"USD","quote":"AED","rate":3.6725},
             {"date":"2026-12-06","base":"USD","quote":"JOD","rate":0.709}]""";

    private HttpServer server;
    private final List<String> requests = new CopyOnWriteArrayList<>();

    @AfterEach
    void stopServer() {
        if (server != null) {
            server.stop(0);
        }
    }

    private FrankfurterCurrencyAdapter adapterAnswering(int status, String body, long delayMillis) throws IOException {
        server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext("/v2/rates", exchange -> {
            requests.add(exchange.getRequestURI().toString());
            try {
                Thread.sleep(delayMillis);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        server.start();
        return new FrankfurterCurrencyAdapter("http://localhost:" + server.getAddress().getPort());
    }

    @Test
    void parsesTheJodRate() throws IOException {
        PriceQuote quote = adapterAnswering(200, RATES, 0).quote(CurrencyCode.JOD);

        assertThat(quote.currency()).isEqualTo(CurrencyCode.JOD);
        assertThat(quote.rate()).isEqualByComparingTo("0.709");
        assertThat(quote.ratesAvailable()).isTrue();
    }

    @Test
    void parsesTheAedRate() throws IOException {
        PriceQuote quote = adapterAnswering(200, RATES, 0).quote(CurrencyCode.AED);

        assertThat(quote.rate()).isEqualByComparingTo("3.6725");
    }

    @Test
    void callsTheDocumentedRatesEndpoint() throws IOException {
        adapterAnswering(200, RATES, 0).quote(CurrencyCode.JOD);

        assertThat(requests).containsExactly("/v2/rates?base=USD&quotes=JOD,AED");
    }

    @Test
    void usdNeedsNoRequest() throws IOException {
        PriceQuote quote = adapterAnswering(200, RATES, 0).quote(CurrencyCode.USD);

        assertThat(quote).isEqualTo(PriceQuote.usd());
        assertThat(requests).isEmpty();
    }

    @Test
    void serverErrorIsReportedAsUnavailable() throws IOException {
        FrankfurterCurrencyAdapter adapter = adapterAnswering(500, "{}", 0);

        assertThatThrownBy(() -> adapter.quote(CurrencyCode.JOD)).isInstanceOf(ExchangeRateUnavailableException.class);
    }

    @Test
    void malformedBodyIsReportedAsUnavailable() throws IOException {
        FrankfurterCurrencyAdapter adapter = adapterAnswering(200, "not json", 0);

        assertThatThrownBy(() -> adapter.quote(CurrencyCode.JOD)).isInstanceOf(ExchangeRateUnavailableException.class);
    }

    @Test
    void missingQuoteIsReportedAsUnavailable() throws IOException {
        FrankfurterCurrencyAdapter adapter = adapterAnswering(200, "[]", 0);

        assertThatThrownBy(() -> adapter.quote(CurrencyCode.JOD)).isInstanceOf(ExchangeRateUnavailableException.class);
    }

    @Test
    void givesUpAfterTwoSeconds() throws IOException {
        FrankfurterCurrencyAdapter adapter = adapterAnswering(200, RATES, 4000);
        long start = System.nanoTime();

        assertThatThrownBy(() -> adapter.quote(CurrencyCode.JOD)).isInstanceOf(ExchangeRateUnavailableException.class);

        assertThat(Duration.ofNanos(System.nanoTime() - start)).isBetween(Duration.ofMillis(1500), Duration.ofMillis(3500));
    }

    @Test
    void unreachableServerIsReportedAsUnavailable() {
        FrankfurterCurrencyAdapter adapter = new FrankfurterCurrencyAdapter("http://localhost:1");

        assertThatThrownBy(() -> adapter.quote(CurrencyCode.JOD)).isInstanceOf(ExchangeRateUnavailableException.class);
    }
}
