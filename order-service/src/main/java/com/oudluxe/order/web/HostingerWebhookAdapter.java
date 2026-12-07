package com.oudluxe.order.web;

import com.oudluxe.order.application.PlaceOrderCommand;
import com.oudluxe.order.domain.Channel;
import com.oudluxe.order.domain.CurrencyCode;
import com.oudluxe.order.domain.InvalidOrderException;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class HostingerWebhookAdapter {

    static final String ORDER_CREATED = "order.created";

    public PlaceOrderCommand toCommand(HostingerWebhookPayload payload) {
        if (!ORDER_CREATED.equals(payload.type())) {
            throw new InvalidOrderException("Unsupported Hostinger event type " + payload.type());
        }
        HostingerWebhookPayload.Data data = payload.data();
        List<PlaceOrderCommand.Line> lines = data.lineItems().stream()
                .map(item -> new PlaceOrderCommand.Line(item.sku(), item.quantity()))
                .toList();
        return new PlaceOrderCommand(data.customer().email(), Channel.ONLINE, CurrencyCode.USD, lines);
    }
}
