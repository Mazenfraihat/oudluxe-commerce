package com.oudluxe.acceptance;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

import static org.assertj.core.api.Assertions.assertThat;

class ExchangeRateDownAcceptanceTest {

    private static TestEnvironment environment;
    private static Api api;

    @BeforeAll
    static void startServices() {
        environment = TestEnvironment.start(false, true);
        api = environment.api();
    }

    @AfterAll
    static void stopServices() {
        environment.close();
    }

    @Test
    void AC7_with_the_exchange_rate_api_down_products_fall_back_to_usd_and_orders_still_succeed() {
        ApiResponse products = api.products("JOD");

        assertThat(products.status()).isEqualTo(200);
        assertThat(products.body().get("currency").stringValue()).isEqualTo("USD");
        assertThat(products.body().get("ratesAvailable").booleanValue()).isFalse();
        JsonNode amber = products.body().get("products").get(0);
        assertThat(amber.get("price").decimalValue()).isEqualByComparingTo("35.00");

        ApiResponse accepted = api.placeOrder("""
                {"customerEmail":"layla@example.com","channel":"ONLINE","currency":"JOD",
                 "items":[{"sku":"OUD-AMBER","quantity":1}]}""");

        assertThat(accepted.status()).isEqualTo(202);
        assertThat(accepted.body().get("currency").stringValue()).isEqualTo("USD");
        assertThat(accepted.body().get("ratesAvailable").booleanValue()).isFalse();
        assertThat(accepted.body().get("total").decimalValue()).isEqualByComparingTo("35.00");
        assertThat(api.awaitFinalStatus(accepted.body().get("id").stringValue())).isEqualTo("CONFIRMED");
    }
}
