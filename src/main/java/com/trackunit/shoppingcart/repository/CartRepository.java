package com.trackunit.shoppingcart.repository;

import com.trackunit.shoppingcart.entity.Cart;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CartRepository extends JpaRepository<Cart, Long> {
}
