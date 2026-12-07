package com.oudluxe.order.web;

import com.oudluxe.order.application.PlaceOrderCommand;
import com.oudluxe.order.domain.Channel;
import com.oudluxe.order.domain.CurrencyCode;
import com.oudluxe.order.domain.InvalidOrderException;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class HostingerWebhookAdapterTest {

    private final HostingerWebhookAdapter adapter = new HostingerWebhookAdapter();

    private HostingerWebhookPayload payload(String type) {
        return new HostingerWebhookPayload(type, new HostingerWebhookPayload.Data("hst-1001",
                new HostingerWebhookPayload.Customer("nour@example.com", "Nour Haddad"),
                List.of(new HostingerWebhookPayload.LineItem("MUSK-WHITE", 3),
                        new HostingerWebhookPayload.LineItem("OUD-AMBER", 1))));
    }

    @Test
    void turnsAnOrderCreatedWebhookIntoAnOnlineCommand() {
        PlaceOrderCommand command = adapter.toCommand(payload("order.created"));

        assertThat(command.customerEmail()).isEqualTo("nour@example.com");
        assertThat(command.channel()).isEqualTo(Channel.ONLINE);
        assertThat(command.currency()).isEqualTo(CurrencyCode.USD);
        assertThat(command.lines()).containsExactly(
                new PlaceOrderCommand.Line("MUSK-WHITE", 3), new PlaceOrderCommand.Line("OUD-AMBER", 1));
    }

    @Test
    void rejectsOtherEventTypes() {
        assertThatThrownBy(() -> adapter.toCommand(payload("product.updated")))
                .isInstanceOf(InvalidOrderException.class)
                .hasMessage("Unsupported Hostinger event type product.updated");
    }
}
