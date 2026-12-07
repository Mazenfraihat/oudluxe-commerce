package com.oudluxe.notification.infrastructure;

import com.oudluxe.contracts.DomainEvent;
import com.oudluxe.notification.domain.ProcessedEventStore;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class AbstractEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(AbstractEventConsumer.class);

    private final ProcessedEventStore processedEvents;

    protected AbstractEventConsumer(ProcessedEventStore processedEvents) {
        this.processedEvents = processedEvents;
    }

    public final void consume(DomainEvent event) {
        if (processedEvents.contains(event.eventId())) {
            log.info("Skipping duplicate {} {}", event.getClass().getSimpleName(), event.eventId());
            return;
        }
        handle(event);
        processedEvents.add(event.eventId());
    }

    protected abstract void handle(DomainEvent event);
}
