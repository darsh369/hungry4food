package com.sapient.hfforderservice.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;
import java.util.List;

/** The parts of hff-merchant-service's menu response that the order service needs. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record MerchantMenu(Restaurant restaurant, List<Product> products) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Restaurant(String id, String ownerId, String name, boolean open, Address address) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Address(String city) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Product(String id, String name, BigDecimal price, boolean veg, boolean available) {
    }
}
