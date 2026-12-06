package com.trackunit.shoppingcart.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;

import java.math.BigDecimal;

// PATCH body: send price, inventory, or both. Fields left out are not changed.
public record UpdateProductRequest(
        @DecimalMin("0.01") @Digits(integer = 8, fraction = 2)
        BigDecimal price,

        @Min(0)
        Integer inventory
) {

    @AssertTrue(message = "provide price, inventory, or both")
    public boolean isAnyFieldPresent() {
        return price != null || inventory != null;
    }
}
