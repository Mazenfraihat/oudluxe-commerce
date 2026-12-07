package com.oudluxe.order.domain;

import java.util.List;
import java.util.Optional;

public interface ProductCatalog {

    List<Product> findAll();

    Optional<Product> findBySku(String sku);
}
