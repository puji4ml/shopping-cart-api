package com.trackunit.shoppingcart.service;

import com.trackunit.shoppingcart.dto.AddItemRequest;
import com.trackunit.shoppingcart.dto.CartItemResponse;
import com.trackunit.shoppingcart.dto.CartItemsResponse;
import com.trackunit.shoppingcart.dto.UpdateItemRequest;
import com.trackunit.shoppingcart.entity.Cart;
import com.trackunit.shoppingcart.entity.CartItem;
import com.trackunit.shoppingcart.entity.Product;
import com.trackunit.shoppingcart.event.CartCreatedEvent;
import com.trackunit.shoppingcart.event.ItemAddedEvent;
import com.trackunit.shoppingcart.event.ItemQuantityUpdatedEvent;
import com.trackunit.shoppingcart.event.ItemRemovedEvent;
import com.trackunit.shoppingcart.exception.NotFoundException;
import com.trackunit.shoppingcart.exception.QuantityLimitExceededException;
import com.trackunit.shoppingcart.repository.CartItemRepository;
import com.trackunit.shoppingcart.repository.CartRepository;
import com.trackunit.shoppingcart.repository.ProductRepository;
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
    private final ProductRepository productRepository;
    private final ApplicationEventPublisher events;

    public CartService(CartRepository cartRepository, CartItemRepository cartItemRepository,
                       ProductRepository productRepository, ApplicationEventPublisher events) {
        this.cartRepository = cartRepository;
        this.cartItemRepository = cartItemRepository;
        this.productRepository = productRepository;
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

        List<CartItemResponse> items = cartItemRepository.findByCartIdWithProduct(cartId).stream()
                .map(CartItemResponse::from)
                .toList();
        int totalItems = items.stream().mapToInt(CartItemResponse::quantity).sum();
        BigDecimal totalPrice = items.stream()
                .map(CartItemResponse::lineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        log.info("getItems done (cart={}, lines={}, totalItems={}, totalPrice={})",
                cartId, items.size(), totalItems, totalPrice);
        return new CartItemsResponse(cartId, items, totalItems, totalPrice);
    }

    // created = true when a new item row was made, false when an existing item's quantity grew.
    public record AddItemResult(CartItem item, boolean created) {
    }

    // New product: creates the item at the product's current price. Existing product: increases quantity.
    @Transactional
    public AddItemResult addItem(Long cartId, AddItemRequest request) {
        log.info("addItem started (cart={}, product={}, qty={})", cartId, request.productId(), request.quantity());
        Cart cart = requireCart(cartId);
        Product product = productRepository.findById(request.productId())
                .orElseThrow(() -> new NotFoundException("Product %d not found".formatted(request.productId())));

        CartItem item = cartItemRepository.findByCartIdAndProduct_Id(cartId, product.getId()).orElse(null);
        boolean created = item == null;
        if (created) {
            checkQuantity(product, request.quantity());
            log.debug("product {} not in cart {}, creating new item at price {}", product.getId(), cartId, product.getPrice());
            item = cartItemRepository.save(new CartItem(cartId, product, request.quantity()));
            events.publishEvent(ItemAddedEvent.of(cartId, product.getId(), item.getQuantity(), item.getUnitPrice()));
        } else {
            int newQuantity = item.getQuantity() + request.quantity();
            checkQuantity(product, newQuantity);
            log.debug("product {} already in cart {}, quantity {} -> {}",
                    product.getId(), cartId, item.getQuantity(), newQuantity);
            item.setQuantity(newQuantity);
            events.publishEvent(ItemQuantityUpdatedEvent.of(cartId, product.getId(), newQuantity, request.quantity()));
        }

        cart.touch();
        log.info("addItem done (cart={}, product={}, qty={}, created={})",
                cartId, product.getId(), item.getQuantity(), created);
        return new AddItemResult(item, created);
    }

    // PATCH: sets the quantity. Prices are not editable here; they follow the product.
    @Transactional
    public CartItem updateItem(Long cartId, Long productId, UpdateItemRequest request) {
        log.info("updateItem started (cart={}, product={}, qty={})", cartId, productId, request.quantity());
        Cart cart = requireCart(cartId);
        CartItem item = requireItem(cartId, productId, " Add it first.");

        int oldQuantity = item.getQuantity();
        if (request.quantity() == oldQuantity) {
            log.debug("quantity already {}, nothing changed", oldQuantity);
        } else {
            checkQuantity(item.getProduct(), request.quantity());
            log.debug("quantity {} -> {}", oldQuantity, request.quantity());
            item.setQuantity(request.quantity());
            events.publishEvent(ItemQuantityUpdatedEvent.of(cartId, productId, request.quantity(),
                    request.quantity() - oldQuantity));
            cart.touch();
        }
        log.info("updateItem done (cart={}, product={}, qty={})", cartId, productId, item.getQuantity());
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

    // Quantity must stay within the per-item maximum and the product's stock. Nothing changes if it fails.
    private void checkQuantity(Product product, int quantity) {
        if (quantity > MAX_QUANTITY) {
            throw new QuantityLimitExceededException("Quantity %d for product %d exceeds the maximum of %d"
                    .formatted(quantity, product.getId(), MAX_QUANTITY));
        }
        if (quantity > product.getInventory()) {
            throw new QuantityLimitExceededException("Only %d of product %d in stock, requested %d"
                    .formatted(product.getInventory(), product.getId(), quantity));
        }
    }

    private Cart requireCart(Long cartId) {
        return cartRepository.findById(cartId)
                .orElseThrow(() -> new NotFoundException("Cart %d not found".formatted(cartId)));
    }

    // hint is appended to the 404 message, e.g. " Add it first." for PATCH.
    private CartItem requireItem(Long cartId, Long productId, String hint) {
        return cartItemRepository.findByCartIdAndProduct_Id(cartId, productId)
                .orElseThrow(() -> new NotFoundException(
                        "Product %d is not in cart %d.%s".formatted(productId, cartId, hint)));
    }
}
