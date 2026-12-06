package com.trackunit.shoppingcart.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import java.math.BigDecimal;

// PATCH body: send quantity, unitPrice, or both. Fields left out are not changed.
public record UpdateItemRequest(
        @Min(1) @Max(500)
        Integer quantity,

        @DecimalMin("0.01") @Digits(integer = 8, fraction = 2)
        BigDecimal unitPrice
) {

    @AssertTrue(message = "provide quantity, unitPrice, or both")
    public boolean isAnyFieldPresent() {
        return quantity != null || unitPrice != null;
    }
}
