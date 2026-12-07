package com.oudluxe.inventory.application;

import com.oudluxe.contracts.LowStock;
import com.oudluxe.contracts.StockRejected;
import com.oudluxe.contracts.StockReserved;
import com.oudluxe.inventory.domain.StockLevel;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.util.UUID;

@Component
public class StockEvents {

    private final Clock clock;

    public StockEvents(Clock clock) {
        this.clock = clock;
    }

    public StockReserved reserved(UUID orderId) {
        return new StockReserved(UUID.randomUUID(), clock.instant(), orderId);
    }

    public StockRejected rejected(UUID orderId, String reason) {
        return new StockRejected(UUID.randomUUID(), clock.instant(), orderId, reason);
    }

    public LowStock lowStock(StockLevel level) {
        return new LowStock(UUID.randomUUID(), clock.instant(), level.sku(), level.available(), level.threshold());
    }
}
