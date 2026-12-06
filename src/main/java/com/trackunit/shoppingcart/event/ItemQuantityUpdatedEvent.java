package com.trackunit.shoppingcart.event;

import java.time.Instant;
import java.util.UUID;

// quantityChange = newQuantity - previous quantity (negative when reduced via PATCH).
public record ItemQuantityUpdatedEvent(UUID eventId, Instant occurredAt, Long cartId, Long productId,
                                       int newQuantity, int quantityChange) {

    public static ItemQuantityUpdatedEvent of(Long cartId, Long productId, int newQuantity, int quantityChange) {
        return new ItemQuantityUpdatedEvent(UUID.randomUUID(), Instant.now(), cartId, productId,
                newQuantity, quantityChange);
    }
}
