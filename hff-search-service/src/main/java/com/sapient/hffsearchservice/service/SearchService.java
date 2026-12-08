package com.sapient.hffsearchservice.service;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class SearchService {

    /** A restaurant card for the home page. "source" says whether the ranking came from real orders. */
    public record TrendingItem(JsonNode restaurant, long orderCount) {
    }

    public record TrendingResult(String city, String source, List<TrendingItem> restaurants) {
    }

    private final Downstream downstream;

    public SearchService(Downstream downstream) {
        this.downstream = downstream;
    }

    public Mono<JsonNode> restaurants(String city, String q, int page, int size) {
        return downstream.merchant(uri -> uri.path("/api/v1/merchant/restaurants")
                .queryParamIfPresent("city", java.util.Optional.ofNullable(city))
                .queryParamIfPresent("q", java.util.Optional.ofNullable(q))
                .queryParam("page", page).queryParam("size", size).build());
    }

    public Mono<JsonNode> food(String city, String q, boolean veg, int page, int size) {
        return downstream.merchant(uri -> uri.path("/api/v1/merchant/products/search")
                .queryParam("city", city).queryParam("q", q).queryParam("veg", veg)
                .queryParam("page", page).queryParam("size", size).build());
    }

    public Mono<JsonNode> cities() {
        return downstream.merchant(uri -> uri.path("/api/v1/merchant/restaurants/cities").build());
    }

    /**
     * Most-ordered restaurants in the city this week, with full restaurant details.
     * If the order service is down, or there are no orders yet, falls back to listing the city's restaurants
     * so the home page always has something to show.
     */
    public Mono<TrendingResult> trending(String city, int limit) {
        return downstream.orders(uri -> uri.path("/api/v1/orders/trending")
                        .queryParam("city", city).queryParam("limit", limit).build())
                .onErrorResume(e -> Mono.empty())
                .filter(ranked -> ranked.isArray() && !ranked.isEmpty())
                .flatMap(ranked -> enrich(city, ranked))
                .switchIfEmpty(Mono.defer(() -> fallback(city, limit)));
    }

    private Mono<TrendingResult> enrich(String city, JsonNode ranked) {
        List<String> ids = new ArrayList<>();
        ranked.forEach(r -> ids.add(r.path("restaurantId").asText()));
        return downstream.merchant(uri -> uri.path("/api/v1/merchant/restaurants/batch")
                        .queryParam("ids", String.join(",", ids)).build())
                .map(details -> {
                    Map<String, JsonNode> byId = new HashMap<>();
                    details.forEach(d -> byId.put(d.path("id").asText(), d));
                    List<TrendingItem> items = new ArrayList<>();
                    ranked.forEach(r -> {
                        JsonNode restaurant = byId.get(r.path("restaurantId").asText());
                        if (restaurant != null) {
                            items.add(new TrendingItem(restaurant, r.path("orderCount").asLong()));
                        }
                    });
                    return new TrendingResult(city, "orders", items);
                });
    }

    private Mono<TrendingResult> fallback(String city, int limit) {
        return restaurants(city, null, 0, limit).map(page -> {
            List<TrendingItem> items = new ArrayList<>();
            page.path("content").forEach(r -> items.add(new TrendingItem(r, 0)));
            return new TrendingResult(city, "catalogue", items);
        });
    }
}
