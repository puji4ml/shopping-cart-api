package com.trackunit.shoppingcart.dto;

import com.trackunit.shoppingcart.entity.CartItem;

import java.math.BigDecimal;

public record CartItemResponse(Long productId, int quantity, BigDecimal unitPrice) {

    public static CartItemResponse from(CartItem item) {
        return new CartItemResponse(item.getProductId(), item.getQuantity(), item.getUnitPrice());
    }
}
