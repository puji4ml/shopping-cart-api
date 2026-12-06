package com.trackunit.shoppingcart.service;

import com.trackunit.shoppingcart.dto.CreateProductRequest;
import com.trackunit.shoppingcart.dto.UpdateProductRequest;
import com.trackunit.shoppingcart.entity.Cart;
import com.trackunit.shoppingcart.entity.CartItem;
import com.trackunit.shoppingcart.entity.Product;
import com.trackunit.shoppingcart.event.ItemPriceChangedEvent;
import com.trackunit.shoppingcart.exception.NotFoundException;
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
public class ProductService {

    private static final Logger log = LoggerFactory.getLogger(ProductService.class);

    private final ProductRepository productRepository;
    private final CartItemRepository cartItemRepository;
    private final CartRepository cartRepository;
    private final ApplicationEventPublisher events;

    public ProductService(ProductRepository productRepository, CartItemRepository cartItemRepository,
                          CartRepository cartRepository, ApplicationEventPublisher events) {
        this.productRepository = productRepository;
        this.cartItemRepository = cartItemRepository;
        this.cartRepository = cartRepository;
        this.events = events;
    }

    @Transactional
    public Product createProduct(CreateProductRequest request) {
        log.info("createProduct started (name={}, price={}, inventory={})",
                request.name(), request.price(), request.inventory());
        Product product = productRepository.save(new Product(request.name(), request.brand(), request.price(),
                request.inventory(), request.description()));
        log.info("createProduct done (product={})", product.getId());
        return product;
    }

    @Transactional(readOnly = true)
    public List<Product> listProducts() {
        List<Product> products = productRepository.findAllByOrderByIdAsc();
        log.info("listProducts done ({} products)", products.size());
        return products;
    }

    @Transactional(readOnly = true)
    public Product getProduct(Long productId) {
        return requireProduct(productId);
    }

    // PATCH: changes price, inventory, or both. A price change is copied into every cart holding the
    // product, and each affected cart gets its own ItemPriceChangedEvent, all in one transaction.
    @Transactional
    public Product updateProduct(Long productId, UpdateProductRequest request) {
        log.info("updateProduct started (product={}, price={}, inventory={})",
                productId, request.price(), request.inventory());
        Product product = requireProduct(productId);

        if (request.inventory() != null && request.inventory() != product.getInventory()) {
            log.debug("inventory {} -> {}", product.getInventory(), request.inventory());
            product.setInventory(request.inventory());
        }

        // compareTo, not equals: 9.9 and 9.90 are the same price.
        if (request.price() != null && request.price().compareTo(product.getPrice()) != 0) {
            log.debug("price {} -> {}", product.getPrice(), request.price());
            product.setPrice(request.price());
            BigDecimal newPrice = product.getPrice();

            List<CartItem> lines = cartItemRepository.findByProduct_Id(productId);
            for (CartItem line : lines) {
                BigDecimal oldPrice = line.getUnitPrice();
                line.setUnitPrice(newPrice);
                events.publishEvent(ItemPriceChangedEvent.of(line.getCartId(), productId, oldPrice, newPrice));
            }
            cartRepository.findAllById(lines.stream().map(CartItem::getCartId).toList()).forEach(Cart::touch);
            log.debug("new price copied into {} cart(s)", lines.size());
        }

        log.info("updateProduct done (product={}, price={}, inventory={})",
                productId, product.getPrice(), product.getInventory());
        return product;
    }

    private Product requireProduct(Long productId) {
        return productRepository.findById(productId)
                .orElseThrow(() -> new NotFoundException("Product %d not found".formatted(productId)));
    }
}
