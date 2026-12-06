package com.trackunit.shoppingcart.event;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

// A product that was not in the cart has been added.
public record ItemAddedEvent(UUID eventId, Instant occurredAt, Long cartId, Long productId,
                             int quantity, BigDecimal unitPrice) {

    public static ItemAddedEvent of(Long cartId, Long productId, int quantity, BigDecimal unitPrice) {
        return new ItemAddedEvent(UUID.randomUUID(), Instant.now(), cartId, productId, quantity, unitPrice);
    }
}
