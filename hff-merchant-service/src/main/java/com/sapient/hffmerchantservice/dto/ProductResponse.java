package com.sapient.hffmerchantservice.dto;

import com.sapient.hffmerchantservice.model.Product;

import java.math.BigDecimal;

public record ProductResponse(String id, String restaurantId, String name, String description, BigDecimal price,
                              boolean veg, String category, String imageUrl, boolean available) {

    public static ProductResponse from(Product p) {
        return new ProductResponse(p.getId(), p.getRestaurantId(), p.getName(), p.getDescription(), p.getPrice(),
                p.isVeg(), p.getCategory(), p.getImageUrl(), p.isAvailable());
    }
}
