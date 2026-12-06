package com.trackunit.shoppingcart.exception;

// Unknown cart, or product not in the cart. Mapped to 404.
public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }
}
