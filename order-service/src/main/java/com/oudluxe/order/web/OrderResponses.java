package com.oudluxe.order.web;

import com.oudluxe.order.domain.Order;
import org.springframework.http.ResponseEntity;

import java.net.URI;

final class OrderResponses {

    private OrderResponses() {
    }

    static ResponseEntity<OrderResponse> accepted(Order order) {
        return ResponseEntity.accepted()
                .location(URI.create("/api/v1/orders/" + order.id()))
                .body(OrderResponse.from(order));
    }
}
