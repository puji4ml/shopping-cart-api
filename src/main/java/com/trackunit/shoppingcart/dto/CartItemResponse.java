package com.trackunit.shoppingcart.dto;

import com.trackunit.shoppingcart.entity.CartItem;

import java.math.BigDecimal;

public record CartItemResponse(Long productId, String name, String brand, BigDecimal unitPrice, int quantity,
                               BigDecimal lineTotal) {

    public static CartItemResponse from(CartItem item) {
        return new CartItemResponse(item.getProductId(), item.getProduct().getName(), item.getProduct().getBrand(),
                item.getUnitPrice(), item.getQuantity(), item.getLineTotal());
    }
}
