package com.oudluxe.inventory.application;

import com.oudluxe.contracts.OrderLine;
import com.oudluxe.contracts.OrderPlaced;
import com.oudluxe.inventory.domain.EventPublisher;
import com.oudluxe.inventory.domain.StockException;
import com.oudluxe.inventory.domain.StockLevel;
import com.oudluxe.inventory.domain.StockRepository;
import com.oudluxe.inventory.domain.UnknownSkuException;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Supplier;

@Service
public class StockService {

    private final ReentrantLock lock = new ReentrantLock();
    private final StockRepository repository;
    private final EventPublisher eventPublisher;
    private final StockEvents stockEvents;

    public StockService(StockRepository repository, EventPublisher eventPublisher, StockEvents stockEvents) {
        this.repository = repository;
        this.eventPublisher = eventPublisher;
        this.stockEvents = stockEvents;
    }

    public void reserve(OrderPlaced order) {
        List<StockLevel> reserved;
        try {
            reserved = reserveAtomically(order.items());
        } catch (StockException e) {
            eventPublisher.publish(stockEvents.rejected(order.orderId(), e.getMessage()));
            return;
        }
        eventPublisher.publish(stockEvents.reserved(order.orderId()));
        reserved.stream().filter(StockLevel::isLow).forEach(this::publishLowStock);
    }

    public StockLevel restock(String sku, int quantity) {
        return underLock(() -> {
            StockLevel restocked = find(sku).restock(quantity);
            repository.save(restocked);
            return restocked;
        });
    }

    public List<StockLevel> findAll() {
        return repository.findAll();
    }

    private List<StockLevel> reserveAtomically(List<OrderLine> lines) {
        Map<String, Integer> requested = quantitiesBySku(lines);
        return underLock(() -> {
            List<StockLevel> updated = new ArrayList<>();
            requested.forEach((sku, quantity) -> updated.add(find(sku).reserve(quantity)));
            updated.forEach(repository::save);
            return updated;
        });
    }

    private <T> T underLock(Supplier<T> action) {
        lock.lock();
        try {
            return action.get();
        } finally {
            lock.unlock();
        }
    }

    private Map<String, Integer> quantitiesBySku(List<OrderLine> lines) {
        Map<String, Integer> quantities = new LinkedHashMap<>();
        lines.forEach(line -> quantities.merge(line.sku(), line.quantity(), Integer::sum));
        return quantities;
    }

    private StockLevel find(String sku) {
        return repository.findBySku(sku).orElseThrow(() -> new UnknownSkuException(sku));
    }

    private void publishLowStock(StockLevel level) {
        eventPublisher.publish(stockEvents.lowStock(level));
    }
}
