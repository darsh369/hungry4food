package com.sapient.hffmerchantservice.dto;

import java.util.List;

/** A restaurant with its products. Used for the menu page and for food search results. */
public record MenuResponse(RestaurantResponse restaurant, List<ProductResponse> products) {
}
