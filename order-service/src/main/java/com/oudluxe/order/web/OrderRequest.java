package com.oudluxe.order.web;

import com.oudluxe.order.application.PlaceOrderCommand;
import com.oudluxe.order.domain.Channel;
import com.oudluxe.order.domain.CurrencyCode;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record OrderRequest(
        @NotBlank @Email String customerEmail,
        @NotNull Channel channel,
        CurrencyCode currency,
        @NotEmpty List<@Valid @NotNull OrderItemRequest> items) {

    public PlaceOrderCommand toCommand() {
        List<PlaceOrderCommand.Line> lines = items.stream()
                .map(item -> new PlaceOrderCommand.Line(item.sku(), item.quantity()))
                .toList();
        return new PlaceOrderCommand(customerEmail, channel, currency == null ? CurrencyCode.USD : currency, lines);
    }
}
