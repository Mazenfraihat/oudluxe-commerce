package com.oudluxe.notification.infrastructure;

import com.oudluxe.notification.domain.Notifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class LoggingNotifier implements Notifier {

    private static final Logger log = LoggerFactory.getLogger(LoggingNotifier.class);

    @Override
    public void orderConfirmed(String customerEmail, UUID orderId) {
        log.info("EMAIL to {}: Order {} confirmed", customerEmail, orderId);
    }

    @Override
    public void orderRejected(String customerEmail, UUID orderId, String reason) {
        log.info("EMAIL to {}: Order {} rejected ({})", customerEmail, orderId, reason);
    }

    @Override
    public void lowStock(String sku, int remaining) {
        log.info("ALERT owner: {} low stock ({} left)", sku, remaining);
    }
}
