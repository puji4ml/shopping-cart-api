package com.trackunit.shoppingcart.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

// PATCH body for a cart item: sets the quantity. Prices come from the product, not the client.
public record UpdateItemRequest(
        @NotNull @Min(1) @Max(500)
        Integer quantity
) {
}
