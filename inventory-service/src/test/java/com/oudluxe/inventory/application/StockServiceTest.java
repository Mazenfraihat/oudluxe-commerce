package com.oudluxe.inventory.application;

import com.oudluxe.contracts.LowStock;
import com.oudluxe.contracts.OrderPlaced;
import com.oudluxe.contracts.StockRejected;
import com.oudluxe.contracts.StockReserved;
import com.oudluxe.inventory.TestFixtures.RecordingEventPublisher;
import com.oudluxe.inventory.domain.InvalidQuantityException;
import com.oudluxe.inventory.domain.StockLevel;
import com.oudluxe.inventory.domain.UnknownSkuException;
import com.oudluxe.inventory.infrastructure.InMemoryStockRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.ZoneOffset;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static com.oudluxe.inventory.TestFixtures.NOW;
import static com.oudluxe.inventory.TestFixtures.line;
import static com.oudluxe.inventory.TestFixtures.orderPlaced;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class StockServiceTest {

    private InMemoryStockRepository repository;
    private RecordingEventPublisher publisher;
    private StockService service;

    @BeforeEach
    void setUp() {
        repository = new InMemoryStockRepository();
        publisher = new RecordingEventPublisher();
        service = new StockService(repository, publisher, new StockEvents(Clock.fixed(NOW, ZoneOffset.UTC)));
    }

    private int available(String sku) {
        return repository.findBySku(sku).orElseThrow().available();
    }

    @Test
    void reservesEveryItemAndPublishesStockReserved() {
        OrderPlaced order = orderPlaced(line("OUD-AMBER", 2));

        service.reserve(order);

        assertThat(available("OUD-AMBER")).isEqualTo(18);
        assertThat(publisher.eventsOf(StockReserved.class)).singleElement()
                .satisfies(event -> assertThat(event.orderId()).isEqualTo(order.orderId()));
        assertThat(publisher.eventsOf(StockRejected.class)).isEmpty();
        assertThat(publisher.eventsOf(LowStock.class)).isEmpty();
    }

    @Test
    void rejectsWhenAnItemIsShortAndReservesNothing() {
        OrderPlaced order = orderPlaced(line("OUD-AMBER", 2), line("ROSE-TAIF", 7));

        service.reserve(order);

        assertThat(available("OUD-AMBER")).isEqualTo(20);
        assertThat(available("ROSE-TAIF")).isEqualTo(6);
        assertThat(publisher.eventsOf(StockRejected.class)).singleElement().satisfies(event -> {
            assertThat(event.orderId()).isEqualTo(order.orderId());
            assertThat(event.reason()).isEqualTo("Insufficient stock for ROSE-TAIF: requested 7, available 6");
        });
        assertThat(publisher.eventsOf(StockReserved.class)).isEmpty();
    }

    @Test
    void rejectsAnOrderWithAnUnknownSkuAndReservesNothing() {
        service.reserve(orderPlaced(line("OUD-AMBER", 1), line("NOPE", 1)));

        assertThat(available("OUD-AMBER")).isEqualTo(20);
        assertThat(publisher.eventsOf(StockRejected.class)).singleElement()
                .satisfies(event -> assertThat(event.reason()).isEqualTo("Unknown SKU NOPE"));
    }

    @Test
    void rejectsNonPositiveQuantitiesInsteadOfAddingStock() {
        service.reserve(orderPlaced(line("OUD-AMBER", -5)));

        assertThat(available("OUD-AMBER")).isEqualTo(20);
        assertThat(publisher.eventsOf(StockRejected.class)).hasSize(1);
    }

    @Test
    void mergesRepeatedLinesOfTheSameSkuBeforeChecking() {
        service.reserve(orderPlaced(line("ROSE-TAIF", 4), line("ROSE-TAIF", 3)));

        assertThat(available("ROSE-TAIF")).isEqualTo(6);
        assertThat(publisher.eventsOf(StockRejected.class)).hasSize(1);
    }

    @Test
    void publishesLowStockWhenAReservationLeavesTheThresholdReached() {
        service.reserve(orderPlaced(line("ROSE-TAIF", 1)));

        assertThat(publisher.eventsOf(LowStock.class)).singleElement().satisfies(event -> {
            assertThat(event.sku()).isEqualTo("ROSE-TAIF");
            assertThat(event.remaining()).isEqualTo(5);
            assertThat(event.threshold()).isEqualTo(5);
        });
    }

    @Test
    void publishesLowStockAtZeroForTheLastCarScent() {
        service.reserve(orderPlaced(line("CAR-OUD", 1)));

        assertThat(publisher.eventsOf(LowStock.class)).singleElement()
                .satisfies(event -> assertThat(event.remaining()).isZero());
    }

    @Test
    void publishesStockReservedBeforeLowStock() {
        service.reserve(orderPlaced(line("ROSE-TAIF", 1)));

        assertThat(publisher.events()).hasSize(2);
        assertThat(publisher.events().getFirst()).isInstanceOf(StockReserved.class);
        assertThat(publisher.events().getLast()).isInstanceOf(LowStock.class);
    }

    @Test
    void restockAddsUnitsAndReturnsTheNewLevel() {
        StockLevel level = service.restock("ROSE-TAIF", 10);

        assertThat(level.available()).isEqualTo(16);
        assertThat(available("ROSE-TAIF")).isEqualTo(16);
    }

    @Test
    void restockOfUnknownSkuFails() {
        assertThatThrownBy(() -> service.restock("NOPE", 1)).isInstanceOf(UnknownSkuException.class);
    }

    @Test
    void restockOfNonPositiveQuantityFails() {
        assertThatThrownBy(() -> service.restock("ROSE-TAIF", 0)).isInstanceOf(InvalidQuantityException.class);
        assertThat(available("ROSE-TAIF")).isEqualTo(6);
    }

    @Test
    void twoThreadsReservingTheLastCarOudLeaveExactlyOneWinner() throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            for (int round = 0; round < 300; round++) {
                setUp();
                CountDownLatch start = new CountDownLatch(1);
                Future<?> first = pool.submit(() -> reserveAfter(start, orderPlaced(line("CAR-OUD", 1))));
                Future<?> second = pool.submit(() -> reserveAfter(start, orderPlaced(line("CAR-OUD", 1))));
                start.countDown();
                first.get();
                second.get();

                assertThat(publisher.eventsOf(StockReserved.class)).hasSize(1);
                assertThat(publisher.eventsOf(StockRejected.class)).hasSize(1);
                assertThat(available("CAR-OUD")).isZero();
            }
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void manyConcurrentOrdersNeverOversellAndNeverReserveHalfAnOrder() throws Exception {
        int threads = 16;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        try {
            CountDownLatch start = new CountDownLatch(1);
            java.util.List<Future<?>> futures = new java.util.ArrayList<>();
            for (int i = 0; i < threads; i++) {
                futures.add(pool.submit(() -> reserveAfter(start, orderPlaced(line("OUD-AMBER", 3), line("MUSK-WHITE", 3)))));
            }
            start.countDown();
            for (Future<?> future : futures) {
                future.get();
            }

            assertThat(publisher.eventsOf(StockReserved.class)).hasSize(5);
            assertThat(publisher.eventsOf(StockRejected.class)).hasSize(11);
            assertThat(available("OUD-AMBER")).isEqualTo(5);
            assertThat(available("MUSK-WHITE")).isZero();
        } finally {
            pool.shutdownNow();
        }
    }

    private void reserveAfter(CountDownLatch start, OrderPlaced order) {
        try {
            start.await();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return;
        }
        service.reserve(order);
    }
}
