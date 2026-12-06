package com.trackunit.shoppingcart.event;

import java.time.Instant;
import java.util.UUID;

public record CartCreatedEvent(UUID eventId, Instant occurredAt, Long cartId) {

    public static CartCreatedEvent of(Long cartId) {
        return new CartCreatedEvent(UUID.randomUUID(), Instant.now(), cartId);
    }
}
