package com.sapient.hffsearchservice.web;

import com.fasterxml.jackson.databind.JsonNode;
import com.sapient.hffsearchservice.service.SearchService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

/** Public, read-only search API used by the home and search pages. */
@RestController
@RequestMapping("/api/v1/search")
public class SearchController {

    private final SearchService search;

    public SearchController(SearchService search) {
        this.search = search;
    }

    @GetMapping("/restaurants")
    public Mono<JsonNode> restaurants(@RequestParam String city,
                                      @RequestParam(required = false) String q,
                                      @RequestParam(defaultValue = "0") int page,
                                      @RequestParam(defaultValue = "12") int size) {
        return search.restaurants(city, q, Math.max(page, 0), clamp(size));
    }

    @GetMapping("/food")
    public Mono<JsonNode> food(@RequestParam String city,
                               @RequestParam String q,
                               @RequestParam(defaultValue = "false") boolean veg,
                               @RequestParam(defaultValue = "0") int page,
                               @RequestParam(defaultValue = "10") int size) {
        if (q.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter a dish to search for");
        }
        return search.food(city, q, veg, Math.max(page, 0), clamp(size));
    }

    @GetMapping("/cities")
    public Mono<JsonNode> cities() {
        return search.cities();
    }

    @GetMapping("/trending")
    public Mono<SearchService.TrendingResult> trending(@RequestParam String city,
                                                       @RequestParam(defaultValue = "6") int limit) {
        return search.trending(city, Math.min(Math.max(limit, 1), 12));
    }

    private static int clamp(int size) {
        return Math.min(Math.max(size, 1), 50);
    }
}
