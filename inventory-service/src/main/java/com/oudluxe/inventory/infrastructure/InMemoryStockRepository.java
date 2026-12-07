package com.oudluxe.inventory.infrastructure;

import com.oudluxe.inventory.domain.StockLevel;
import com.oudluxe.inventory.domain.StockRepository;
import org.springframework.stereotype.Repository;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
public class InMemoryStockRepository implements StockRepository {

    private final Map<String, StockLevel> levels = new LinkedHashMap<>();

    public InMemoryStockRepository() {
        save(new StockLevel("OUD-AMBER", 20, 5));
        save(new StockLevel("MUSK-WHITE", 15, 5));
        save(new StockLevel("ROSE-TAIF", 6, 5));
        save(new StockLevel("CAR-OUD", 1, 1));
    }

    @Override
    public synchronized List<StockLevel> findAll() {
        return List.copyOf(levels.values());
    }

    @Override
    public synchronized Optional<StockLevel> findBySku(String sku) {
        return Optional.ofNullable(levels.get(sku));
    }

    @Override
    public synchronized void save(StockLevel level) {
        levels.put(level.sku(), level);
    }
}
