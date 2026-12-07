package com.oudluxe.order.web;

import com.oudluxe.order.application.OrderService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/webhooks/hostinger")
public class HostingerWebhookController {

    private final HostingerWebhookAdapter adapter;
    private final OrderService orderService;

    public HostingerWebhookController(HostingerWebhookAdapter adapter, OrderService orderService) {
        this.adapter = adapter;
        this.orderService = orderService;
    }

    @PostMapping
    public ResponseEntity<OrderResponse> receive(@Valid @RequestBody HostingerWebhookPayload payload) {
        return OrderController.accepted(orderService.placeOrder(adapter.toCommand(payload)));
    }
}
