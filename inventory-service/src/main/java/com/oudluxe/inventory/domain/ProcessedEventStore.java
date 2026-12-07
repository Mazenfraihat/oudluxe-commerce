package com.oudluxe.inventory.domain;

import java.util.UUID;

public interface ProcessedEventStore {

    boolean contains(UUID eventId);

    void add(UUID eventId);
}
