package com.trackunit.shoppingcart.event;

import java.time.Instant;
import java.util.UUID;

// quantity = how many units were in the cart when the item was removed.
public record ItemRemovedEvent(UUID eventId, Instant occurredAt, Long cartId, Long productId, int quantity) {

    public static ItemRemovedEvent of(Long cartId, Long productId, int quantity) {
        return new ItemRemovedEvent(UUID.randomUUID(), Instant.now(), cartId, productId, quantity);
    }
}
