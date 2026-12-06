package com.trackunit.shoppingcart.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

// The price is not sent: it comes from the product.
public record AddItemRequest(
        @NotNull @Positive
        Long productId,

        @NotNull @Min(1) @Max(500)
        Integer quantity
) {
}
