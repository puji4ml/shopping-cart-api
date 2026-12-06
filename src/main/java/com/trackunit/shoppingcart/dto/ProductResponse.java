package com.trackunit.shoppingcart.dto;

import com.trackunit.shoppingcart.entity.Product;

import java.math.BigDecimal;

public record ProductResponse(Long id, String name, String brand, BigDecimal price, int inventory,
                              String description) {

    public static ProductResponse from(Product p) {
        return new ProductResponse(p.getId(), p.getName(), p.getBrand(), p.getPrice(), p.getInventory(),
                p.getDescription());
    }
}
