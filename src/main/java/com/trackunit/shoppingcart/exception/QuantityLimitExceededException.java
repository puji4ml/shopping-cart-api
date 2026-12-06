package com.trackunit.shoppingcart.exception;

// Adding would push an item past the maximum quantity. Mapped to 400; nothing is changed.
public class QuantityLimitExceededException extends RuntimeException {

    public QuantityLimitExceededException(String message) {
        super(message);
    }
}
