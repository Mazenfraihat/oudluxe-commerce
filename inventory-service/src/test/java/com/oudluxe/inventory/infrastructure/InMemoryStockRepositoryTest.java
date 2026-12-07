package com.oudluxe.inventory.infrastructure;

import com.oudluxe.inventory.domain.StockLevel;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class InMemoryStockRepositoryTest {

    private final InMemoryStockRepository repository = new InMemoryStockRepository();

    @Test
    void isSeededExactlyAsInTheContextDocument() {
        assertThat(repository.findAll()).containsExactly(
                new StockLevel("OUD-AMBER", 20, 5),
                new StockLevel("MUSK-WHITE", 15, 5),
                new StockLevel("ROSE-TAIF", 6, 5),
                new StockLevel("CAR-OUD", 1, 1));
    }

    @Test
    void saveReplacesTheLevelForASku() {
        repository.save(new StockLevel("OUD-AMBER", 18, 5));

        assertThat(repository.findBySku("OUD-AMBER")).contains(new StockLevel("OUD-AMBER", 18, 5));
        assertThat(repository.findAll()).hasSize(4);
    }

    @Test
    void unknownSkuIsEmpty() {
        assertThat(repository.findBySku("NOPE")).isEmpty();
    }
}
