package com.oudluxe.notification.infrastructure;

import com.oudluxe.notification.domain.ProcessedEventStore;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class InMemoryProcessedEventStore implements ProcessedEventStore {

    private final Set<UUID> processed = ConcurrentHashMap.newKeySet();

    @Override
    public boolean contains(UUID eventId) {
        return processed.contains(eventId);
    }

    @Override
    public void add(UUID eventId) {
        processed.add(eventId);
    }
}
