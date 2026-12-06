package com.trackunit.shoppingcart.repository;

import com.trackunit.shoppingcart.entity.CartItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface CartItemRepository extends JpaRepository<CartItem, Long> {

    // "join fetch" loads each item's product in the same SQL query (one query, not one per item).
    @Query("select ci from CartItem ci join fetch ci.product where ci.cartId = :cartId order by ci.id")
    List<CartItem> findByCartIdWithProduct(Long cartId);

    // "Product_Id" (underscore) means product.id. Without it Spring looks for a productId field, which
    // does not exist; CartItem.getProductId() is only a convenience getter.
    Optional<CartItem> findByCartIdAndProduct_Id(Long cartId, Long productId);

    // Every cart line holding this product, used to sync prices when the product price changes.
    List<CartItem> findByProduct_Id(Long productId);
}
