package com.trackunit.shoppingcart.controller;

import com.trackunit.shoppingcart.dto.AddItemRequest;
import com.trackunit.shoppingcart.dto.CartItemResponse;
import com.trackunit.shoppingcart.dto.CartItemsResponse;
import com.trackunit.shoppingcart.dto.CartResponse;
import com.trackunit.shoppingcart.dto.UpdateItemRequest;
import com.trackunit.shoppingcart.service.CartService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/carts")
public class CartController {

    private final CartService cartService;

    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CartResponse createCart() {
        return CartResponse.from(cartService.createCart());
    }

    @GetMapping("/{cartId}/items")
    public CartItemsResponse getItems(@PathVariable Long cartId) {
        return cartService.getItems(cartId);
    }

    // 201 when a new item was created, 200 when an existing item's quantity was increased.
    @PostMapping("/{cartId}/items")
    public ResponseEntity<CartItemResponse> addItem(@PathVariable Long cartId,
                                                    @Valid @RequestBody AddItemRequest request) {
        CartService.AddItemResult result = cartService.addItem(cartId, request);
        HttpStatus status = result.created() ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).body(CartItemResponse.from(result.item()));
    }

    @PatchMapping("/{cartId}/items/{productId}")
    public CartItemResponse updateItem(@PathVariable Long cartId, @PathVariable Long productId,
                                       @Valid @RequestBody UpdateItemRequest request) {
        return CartItemResponse.from(cartService.updateItem(cartId, productId, request));
    }

    @DeleteMapping("/{cartId}/items/{productId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeItem(@PathVariable Long cartId, @PathVariable Long productId) {
        cartService.removeItem(cartId, productId);
    }
}
