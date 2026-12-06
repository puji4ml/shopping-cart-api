package com.trackunit.shoppingcart.service;

import com.trackunit.shoppingcart.dto.AddItemRequest;
import com.trackunit.shoppingcart.dto.CartItemResponse;
import com.trackunit.shoppingcart.dto.CartItemsResponse;
import com.trackunit.shoppingcart.dto.UpdateItemRequest;
import com.trackunit.shoppingcart.entity.Cart;
import com.trackunit.shoppingcart.entity.CartItem;
import com.trackunit.shoppingcart.event.CartCreatedEvent;
import com.trackunit.shoppingcart.event.ItemAddedEvent;
import com.trackunit.shoppingcart.event.ItemPriceChangedEvent;
import com.trackunit.shoppingcart.event.ItemQuantityUpdatedEvent;
import com.trackunit.shoppingcart.event.ItemRemovedEvent;
import com.trackunit.shoppingcart.exception.NotFoundException;
import com.trackunit.shoppingcart.exception.QuantityLimitExceededException;
import com.trackunit.shoppingcart.repository.CartItemRepository;
import com.trackunit.shoppingcart.repository.CartRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class CartService {

    private static final Logger log = LoggerFactory.getLogger(CartService.class);
    private static final int MAX_QUANTITY = 500;

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final ApplicationEventPublisher events;

    public CartService(CartRepository cartRepository, CartItemRepository cartItemRepository,
                       ApplicationEventPublisher events) {
        this.cartRepository = cartRepository;
        this.cartItemRepository = cartItemRepository;
        this.events = events;
    }

    @Transactional
    public Cart createCart() {
        log.info("createCart started");
        Cart cart = cartRepository.save(new Cart());
        events.publishEvent(CartCreatedEvent.of(cart.getId()));
        log.info("createCart done (cart={})", cart.getId());
        return cart;
    }

    @Transactional(readOnly = true)
    public CartItemsResponse getItems(Long cartId) {
        log.info("getItems started (cart={})", cartId);
        requireCart(cartId);

        List<CartItemResponse> items = cartItemRepository.findByCartIdOrderByIdAsc(cartId).stream()
                .map(CartItemResponse::from)
                .toList();
        int totalItems = items.stream().mapToInt(CartItemResponse::quantity).sum();
        BigDecimal totalPrice = items.stream()
                .map(i -> i.unitPrice().multiply(BigDecimal.valueOf(i.quantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        log.info("getItems done (cart={}, lines={}, totalItems={}, totalPrice={})",
                cartId, items.size(), totalItems, totalPrice);
        return new CartItemsResponse(cartId, items, totalItems, totalPrice);
    }

    // created = true when a new item row was made, false when an existing item's quantity grew.
    public record AddItemResult(CartItem item, boolean created) {
    }

    // New product: creates the item. Existing product: increases quantity, keeps the stored price.
    @Transactional
    public AddItemResult addItem(Long cartId, AddItemRequest request) {
        log.info("addItem started (cart={}, product={}, qty={}, price={})",
                cartId, request.productId(), request.quantity(), request.unitPrice());
        Cart cart = requireCart(cartId);

        CartItem item = cartItemRepository.findByCartIdAndProductId(cartId, request.productId()).orElse(null);
        boolean created = item == null;
        if (created) {
            log.debug("product {} not in cart {}, creating new item", request.productId(), cartId);
            item = cartItemRepository.save(
                    new CartItem(cartId, request.productId(), request.quantity(), request.unitPrice()));
            events.publishEvent(ItemAddedEvent.of(cartId, item.getProductId(), item.getQuantity(), item.getUnitPrice()));
        } else {
            int newQuantity = item.getQuantity() + request.quantity();
            if (newQuantity > MAX_QUANTITY) {
                throw new QuantityLimitExceededException("Product %d already has quantity %d in cart %d; adding %d exceeds the maximum of %d"
                        .formatted(request.productId(), item.getQuantity(), cartId, request.quantity(), MAX_QUANTITY));
            }
            log.debug("product {} already in cart {}, quantity {} -> {} (stored price kept)",
                    request.productId(), cartId, item.getQuantity(), newQuantity);
            item.setQuantity(newQuantity);
            events.publishEvent(ItemQuantityUpdatedEvent.of(cartId, item.getProductId(), newQuantity, request.quantity()));
        }

        cart.touch();
        log.info("addItem done (cart={}, product={}, qty={}, created={})",
                cartId, item.getProductId(), item.getQuantity(), created);
        return new AddItemResult(item, created);
    }

    // PATCH: changes only the fields sent. Each real change publishes its own event.
    @Transactional
    public CartItem updateItem(Long cartId, Long productId, UpdateItemRequest request) {
        log.info("updateItem started (cart={}, product={}, qty={}, price={})",
                cartId, productId, request.quantity(), request.unitPrice());
        Cart cart = requireCart(cartId);
        CartItem item = requireItem(cartId, productId, " Add it first.");
        boolean changed = false;

        if (request.quantity() != null && request.quantity() != item.getQuantity()) {
            int oldQuantity = item.getQuantity();
            log.debug("quantity {} -> {}", oldQuantity, request.quantity());
            item.setQuantity(request.quantity());
            events.publishEvent(ItemQuantityUpdatedEvent.of(cartId, productId, request.quantity(),
                    request.quantity() - oldQuantity));
            changed = true;
        }
        // compareTo, not equals: 9.9 and 9.90 are the same price.
        if (request.unitPrice() != null && request.unitPrice().compareTo(item.getUnitPrice()) != 0) {
            BigDecimal oldPrice = item.getUnitPrice();
            log.debug("price {} -> {}", oldPrice, request.unitPrice());
            item.setUnitPrice(request.unitPrice());
            events.publishEvent(ItemPriceChangedEvent.of(cartId, productId, oldPrice, request.unitPrice()));
            changed = true;
        }

        if (changed) {
            cart.touch();
        } else {
            log.debug("values match the stored item, nothing changed");
        }
        log.info("updateItem done (cart={}, product={}, changed={})", cartId, productId, changed);
        return item;
    }

    @Transactional
    public void removeItem(Long cartId, Long productId) {
        log.info("removeItem started (cart={}, product={})", cartId, productId);
        Cart cart = requireCart(cartId);
        CartItem item = requireItem(cartId, productId, "");

        cartItemRepository.delete(item);
        events.publishEvent(ItemRemovedEvent.of(cartId, productId, item.getQuantity()));
        cart.touch();
        log.info("removeItem done (cart={}, product={})", cartId, productId);
    }

    private Cart requireCart(Long cartId) {
        return cartRepository.findById(cartId)
                .orElseThrow(() -> new NotFoundException("Cart %d not found".formatted(cartId)));
    }

    // hint is appended to the 404 message, e.g. " Add it first." for PATCH.
    private CartItem requireItem(Long cartId, Long productId, String hint) {
        return cartItemRepository.findByCartIdAndProductId(cartId, productId)
                .orElseThrow(() -> new NotFoundException(
                        "Product %d is not in cart %d.%s".formatted(productId, cartId, hint)));
    }
}
