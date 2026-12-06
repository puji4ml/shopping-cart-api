package com.trackunit.shoppingcart.dto;

import com.trackunit.shoppingcart.entity.Cart;

import java.time.LocalDateTime;

public record CartResponse(Long cartId, LocalDateTime createdAt) {

    public static CartResponse from(Cart cart) {
        return new CartResponse(cart.getId(), cart.getCreatedAt());
    }
}
