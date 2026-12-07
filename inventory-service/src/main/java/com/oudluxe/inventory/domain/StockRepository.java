package com.oudluxe.inventory.domain;

import java.util.List;
import java.util.Optional;

public interface StockRepository {

    List<StockLevel> findAll();

    Optional<StockLevel> findBySku(String sku);

    void save(StockLevel level);
}
