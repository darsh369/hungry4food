package com.sapient.hffmerchantservice.model;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import org.springframework.data.mongodb.core.mapping.FieldType;

import java.math.BigDecimal;
import java.time.Instant;

@Document(collection = "products")
@Getter
@Setter
@NoArgsConstructor
public class Product {

    @Id
    private String id;

    @Indexed
    private String restaurantId;

    private String name;
    private String description;

    /** Stored as Decimal128 so prices are exact and sortable. */
    @Field(targetType = FieldType.DECIMAL128)
    private BigDecimal price;

    private boolean veg;
    private String category;
    private String imageUrl;

    /** Merchant can hide an item temporarily (out of stock). */
    private boolean available = true;

    /** Soft delete, so past orders still make sense. */
    private boolean deleted;

    private Instant createdAt;
    private Instant updatedAt;
}
