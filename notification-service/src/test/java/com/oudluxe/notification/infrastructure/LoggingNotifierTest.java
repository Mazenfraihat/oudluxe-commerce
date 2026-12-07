package com.oudluxe.notification.infrastructure;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class LoggingNotifierTest {

    private final ListAppender<ILoggingEvent> appender = new ListAppender<>();
    private final Logger logger = (Logger) LoggerFactory.getLogger(LoggingNotifier.class);
    private final LoggingNotifier notifier = new LoggingNotifier();

    @BeforeEach
    void attach() {
        appender.start();
        logger.addAppender(appender);
    }

    @AfterEach
    void detach() {
        logger.detachAppender(appender);
    }

    @Test
    void logsTheConfirmationEmailLine() {
        UUID orderId = UUID.randomUUID();

        notifier.orderConfirmed("layla@example.com", orderId);

        assertThat(appender.list).extracting(ILoggingEvent::getFormattedMessage)
                .containsExactly("EMAIL to layla@example.com: Order " + orderId + " confirmed");
    }

    @Test
    void logsTheRejectionEmailLine() {
        UUID orderId = UUID.randomUUID();

        notifier.orderRejected("layla@example.com", orderId, "Insufficient stock for ROSE-TAIF: requested 7, available 6");

        assertThat(appender.list).extracting(ILoggingEvent::getFormattedMessage).containsExactly(
                "EMAIL to layla@example.com: Order " + orderId
                        + " rejected (Insufficient stock for ROSE-TAIF: requested 7, available 6)");
    }

    @Test
    void logsTheOwnerAlertLine() {
        notifier.lowStock("ROSE-TAIF", 5);

        assertThat(appender.list).extracting(ILoggingEvent::getFormattedMessage)
                .containsExactly("ALERT owner: ROSE-TAIF low stock (5 left)");
    }
}
