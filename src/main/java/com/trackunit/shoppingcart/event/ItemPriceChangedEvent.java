package com.trackunit.shoppingcart.event;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ItemPriceChangedEvent(UUID eventId, Instant occurredAt, Long cartId, Long productId,
                                    BigDecimal oldPrice, BigDecimal newPrice) {

    public static ItemPriceChangedEvent of(Long cartId, Long productId, BigDecimal oldPrice, BigDecimal newPrice) {
        return new ItemPriceChangedEvent(UUID.randomUUID(), Instant.now(), cartId, productId, oldPrice, newPrice);
    }
}
