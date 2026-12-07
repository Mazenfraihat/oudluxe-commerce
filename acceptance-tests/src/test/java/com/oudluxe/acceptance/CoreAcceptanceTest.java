package com.oudluxe.acceptance;

import com.oudluxe.contracts.LowStock;
import com.oudluxe.contracts.OrderPlaced;
import com.oudluxe.contracts.StockReserved;
import com.oudluxe.inventory.domain.StockLevel;
import com.oudluxe.inventory.domain.StockRepository;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

class CoreAcceptanceTest {

    private static final Duration TIMEOUT = Duration.ofSeconds(30);

    private static TestEnvironment environment;
    private static EventTap tap;
    private static Api api;

    @BeforeAll
    static void startServices() {
        environment = TestEnvironment.start(true, true);
        tap = new EventTap(environment.bootstrapServers(), "order-events", "inventory-events");
        api = environment.api();
    }

    @AfterAll
    static void stopServices() throws InterruptedException {
        tap.close();
        environment.close();
    }

    @BeforeEach
    void resetStockAndLogs() {
        StockRepository stock = environment.inventoryBean(StockRepository.class);
        stock.save(new StockLevel("OUD-AMBER", 20, 5));
        stock.save(new StockLevel("MUSK-WHITE", 15, 5));
        stock.save(new StockLevel("ROSE-TAIF", 6, 5));
        stock.save(new StockLevel("CAR-OUD", 1, 1));
        LogCapture.clear();
    }

    private static String idOf(ApiResponse response) {
        return response.body().get("id").stringValue();
    }

    @Test
    void AC1_online_order_for_2_OUD_AMBER_is_confirmed_and_stock_drops_from_20_to_18() {
        assertThat(api.stockOf("OUD-AMBER")).isEqualTo(20);

        ApiResponse accepted = api.placeOrder(Api.orderJson("layla@example.com", "ONLINE", "OUD-AMBER", 2));

        assertThat(accepted.status()).isEqualTo(202);
        assertThat(accepted.body().get("status").stringValue()).isEqualTo("PENDING");
        assertThat(api.awaitFinalStatus(idOf(accepted))).isEqualTo("CONFIRMED");
        assertThat(api.stockOf("OUD-AMBER")).isEqualTo(18);
        assertThat(api.order(idOf(accepted)).body().get("totalUsd").decimalValue()).isEqualByComparingTo("70.00");
    }

    @Test
    void AC2_order_for_7_ROSE_TAIF_is_rejected_and_stock_stays_6() {
        ApiResponse accepted = api.placeOrder(Api.orderJson("layla@example.com", "ONLINE", "ROSE-TAIF", 7));

        assertThat(api.awaitFinalStatus(idOf(accepted))).isEqualTo("REJECTED");
        assertThat(api.stockOf("ROSE-TAIF")).isEqualTo(6);
    }

    @Test
    void AC3_two_simultaneous_orders_for_the_last_CAR_OUD_confirm_exactly_one_and_stock_ends_at_0() {
        CountDownLatch start = new CountDownLatch(1);
        CompletableFuture<ApiResponse> first = CompletableFuture.supplyAsync(() -> placeAfter(start, "first@example.com"));
        CompletableFuture<ApiResponse> second = CompletableFuture.supplyAsync(() -> placeAfter(start, "second@example.com"));
        start.countDown();

        List<String> statuses = new ArrayList<>();
        statuses.add(api.awaitFinalStatus(idOf(first.join())));
        statuses.add(api.awaitFinalStatus(idOf(second.join())));

        assertThat(statuses).containsExactlyInAnyOrder("CONFIRMED", "REJECTED");
        assertThat(api.stockOf("CAR-OUD")).isZero();
    }

    private ApiResponse placeAfter(CountDownLatch start, String email) {
        try {
            start.await();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return api.placeOrder(Api.orderJson(email, "ONLINE", "CAR-OUD", 1));
    }

    @Test
    void AC4_wholesale_order_of_12_MUSK_WHITE_totals_225_and_wholesale_order_of_11_returns_400() {
        ApiResponse twelve = api.placeOrder(Api.orderJson("shop@example.com", "WHOLESALE", "MUSK-WHITE", 12));

        assertThat(twelve.status()).isEqualTo(202);
        assertThat(twelve.body().get("totalUsd").decimalValue()).isEqualByComparingTo("225.00");
        assertThat(api.awaitFinalStatus(idOf(twelve))).isEqualTo("CONFIRMED");

        ApiResponse eleven = api.placeOrder(Api.orderJson("shop@example.com", "WHOLESALE", "MUSK-WHITE", 11));

        assertThat(eleven.status()).isEqualTo(400);
        assertThat(eleven.body().get("code").stringValue()).isEqualTo("INVALID_ORDER");
        assertThat(eleven.body().get("message").stringValue()).contains("12");
    }

    @Test
    void AC5_market_order_for_1_OUD_AMBER_totals_31_50() {
        ApiResponse accepted = api.placeOrder(Api.orderJson("booth@example.com", "MARKET", "OUD-AMBER", 1));

        assertThat(accepted.body().get("totalUsd").decimalValue()).isEqualByComparingTo("31.50");
        assertThat(api.awaitFinalStatus(idOf(accepted))).isEqualTo("CONFIRMED");
    }

    @Test
    void AC6_products_in_JOD_are_converted_with_the_current_rate() {
        ApiResponse response = api.products("JOD");

        assertThat(response.status()).isEqualTo(200);
        assertThat(response.body().get("currency").stringValue()).isEqualTo("JOD");
        assertThat(response.body().get("ratesAvailable").booleanValue()).isTrue();
        JsonNode amber = response.body().get("products").get(0);
        assertThat(amber.get("sku").stringValue()).isEqualTo("OUD-AMBER");
        assertThat(amber.get("priceUsd").decimalValue()).isEqualByComparingTo("35.00");
        assertThat(amber.get("price").decimalValue()).isEqualByComparingTo(new BigDecimal("24.82"));
    }

    @Test
    void AC8_delivering_the_same_OrderPlaced_event_twice_reserves_stock_only_once() {
        ApiResponse accepted = api.placeOrder(Api.orderJson("layla@example.com", "ONLINE", "OUD-AMBER", 2));
        String orderId = idOf(accepted);
        assertThat(api.awaitFinalStatus(orderId)).isEqualTo("CONFIRMED");
        OrderPlaced original = await().atMost(TIMEOUT)
                .until(() -> tap.eventsOf(OrderPlaced.class, event -> event.orderId().toString().equals(orderId)),
                        events -> !events.isEmpty())
                .getFirst();

        environment.publish("order-events", orderId, original);
        ApiResponse marker = api.placeOrder(Api.orderJson("marker@example.com", "ONLINE", "MUSK-WHITE", 1));
        assertThat(api.awaitFinalStatus(idOf(marker))).isEqualTo("CONFIRMED");

        assertThat(api.stockOf("OUD-AMBER")).isEqualTo(18);
        await().atMost(TIMEOUT).until(() -> !tap.eventsOf(StockReserved.class, event -> event.orderId().toString().equals(idOf(marker))).isEmpty());
        assertThat(tap.eventsOf(StockReserved.class, event -> event.orderId().toString().equals(orderId))).hasSize(1);
    }

    @Test
    void AC9_order_leaving_ROSE_TAIF_at_5_publishes_LowStock_and_notifies_the_owner() {
        ApiResponse accepted = api.placeOrder(Api.orderJson("layla@example.com", "ONLINE", "ROSE-TAIF", 1));

        assertThat(api.awaitFinalStatus(idOf(accepted))).isEqualTo("CONFIRMED");
        assertThat(api.stockOf("ROSE-TAIF")).isEqualTo(5);
        await().atMost(TIMEOUT).until(() -> !tap.eventsOf(LowStock.class,
                event -> event.sku().equals("ROSE-TAIF") && event.remaining() == 5).isEmpty());
        await().atMost(TIMEOUT).untilAsserted(() -> assertThat(LogCapture.lines())
                .contains("ALERT owner: ROSE-TAIF low stock (5 left)"));
    }

    @Test
    void AC11_hostinger_webhook_payload_creates_an_order_processed_like_any_other() {
        String payload = """
                {"type":"order.created","data":{"id":"hst-1001",
                 "customer":{"email":"nour@example.com","name":"Nour Haddad"},
                 "line_items":[{"sku":"MUSK-WHITE","quantity":3}]}}""";

        ApiResponse accepted = api.hostingerWebhook(payload);

        assertThat(accepted.status()).isEqualTo(202);
        assertThat(accepted.body().get("channel").stringValue()).isEqualTo("ONLINE");
        assertThat(accepted.body().get("totalUsd").decimalValue()).isEqualByComparingTo("75.00");
        assertThat(api.awaitFinalStatus(idOf(accepted))).isEqualTo("CONFIRMED");
        assertThat(api.stockOf("MUSK-WHITE")).isEqualTo(12);
        await().atMost(TIMEOUT).untilAsserted(() -> assertThat(LogCapture.lines())
                .anyMatch(line -> line.startsWith("EMAIL to nour@example.com: Order " + idOf(accepted) + " confirmed")));
    }

    @Test
    void AC12_orders_without_items_with_quantity_0_or_with_an_invalid_email_return_400() {
        ApiResponse noItems = api.placeOrder("""
                {"customerEmail":"layla@example.com","channel":"ONLINE","items":[]}""");
        ApiResponse zeroQuantity = api.placeOrder(Api.orderJson("layla@example.com", "ONLINE", "OUD-AMBER", 0));
        ApiResponse badEmail = api.placeOrder(Api.orderJson("not-an-email", "ONLINE", "OUD-AMBER", 1));

        for (ApiResponse response : List.of(noItems, zeroQuantity, badEmail)) {
            assertThat(response.status()).isEqualTo(400);
            assertThat(response.body().get("code").stringValue()).isEqualTo("VALIDATION_ERROR");
            assertThat(response.body().get("message").stringValue()).isNotBlank();
        }
        assertThat(api.stockOf("OUD-AMBER")).isEqualTo(20);
    }
}
