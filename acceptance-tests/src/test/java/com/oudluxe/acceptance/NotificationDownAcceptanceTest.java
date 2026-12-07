package com.oudluxe.acceptance;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.TestMethodOrder;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class NotificationDownAcceptanceTest {

    private static TestEnvironment environment;
    private static Api api;

    @BeforeAll
    static void startServicesWithoutNotification() {
        LogCapture.clear();
        environment = TestEnvironment.start(true, false);
        api = environment.api();
    }

    @AfterAll
    static void stopServices() {
        environment.close();
    }

    @Test
    @Order(1)
    void AC10_with_notification_service_stopped_an_order_is_still_confirmed() {
        ApiResponse accepted = api.placeOrder(Api.orderJson("layla@example.com", "ONLINE", "OUD-AMBER", 2));
        String orderId = accepted.body().get("id").stringValue();

        assertThat(api.awaitFinalStatus(orderId)).isEqualTo("CONFIRMED");
        assertThat(api.stockOf("OUD-AMBER")).isEqualTo(18);
        assertThat(LogCapture.lines()).noneMatch(line -> line.contains(orderId));
    }

    @Test
    @Order(2)
    void NFR4_notifications_are_delivered_when_notification_service_returns() {
        ApiResponse accepted = api.placeOrder(Api.orderJson("later@example.com", "ONLINE", "MUSK-WHITE", 1));
        String orderId = accepted.body().get("id").stringValue();
        assertThat(api.awaitFinalStatus(orderId)).isEqualTo("CONFIRMED");

        environment.startNotification();

        await().atMost(Duration.ofSeconds(30)).untilAsserted(() -> assertThat(LogCapture.lines())
                .contains("EMAIL to later@example.com: Order " + orderId + " confirmed"));
    }
}
