package com.oudluxe.order.domain;

import java.util.Optional;
import java.util.UUID;
import java.util.function.UnaryOperator;

public interface OrderRepository {

    void save(Order order);

    Optional<Order> findById(UUID id);

    Optional<Order> update(UUID id, UnaryOperator<Order> change);
}
