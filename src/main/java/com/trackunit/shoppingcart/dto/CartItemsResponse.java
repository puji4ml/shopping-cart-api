package com.trackunit.shoppingcart.dto;

import java.math.BigDecimal;
import java.util.List;

// GET response. totalItems = sum of quantities; totalPrice = sum of quantity * unitPrice. Both computed, never stored.
public record CartItemsResponse(Long cartId, List<CartItemResponse> items, int totalItems, BigDecimal totalPrice) {
}
