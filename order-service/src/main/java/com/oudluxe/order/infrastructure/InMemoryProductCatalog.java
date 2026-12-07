package com.oudluxe.order.infrastructure;

import com.oudluxe.order.domain.Money;
import com.oudluxe.order.domain.Product;
import com.oudluxe.order.domain.ProductCatalog;
import org.springframework.stereotype.Repository;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
public class InMemoryProductCatalog implements ProductCatalog {

    private final Map<String, Product> products = new LinkedHashMap<>();

    public InMemoryProductCatalog() {
        add(new Product("OUD-AMBER", "Amber Oud", Money.of("35.00")));
        add(new Product("MUSK-WHITE", "White Musk", Money.of("25.00")));
        add(new Product("ROSE-TAIF", "Taif Rose", Money.of("40.00")));
        add(new Product("CAR-OUD", "Oud Car Scent", Money.of("12.00")));
    }

    @Override
    public List<Product> findAll() {
        return List.copyOf(products.values());
    }

    @Override
    public Optional<Product> findBySku(String sku) {
        return Optional.ofNullable(products.get(sku));
    }

    private void add(Product product) {
        products.put(product.sku(), product);
    }
}
