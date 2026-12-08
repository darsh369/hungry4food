package com.sapient.hffsearchservice;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sapient.hffsearchservice.service.Downstream;
import com.sapient.hffsearchservice.service.SearchService;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SearchServiceTest {

    private final ObjectMapper json = new ObjectMapper();
    private final Downstream downstream = mock(Downstream.class);
    private final SearchService service = new SearchService(downstream);

    private JsonNode parse(String s) {
        try {
            return json.readTree(s);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    @Test
    void trendingKeepsOrderRankingAndAddsRestaurantDetails() {
        when(downstream.orders(any())).thenReturn(Mono.just(parse("""
                [{"restaurantId":"b","restaurantName":"B","orderCount":9},
                 {"restaurantId":"a","restaurantName":"A","orderCount":3}]""")));
        when(downstream.merchant(any())).thenReturn(Mono.just(parse("""
                [{"id":"a","name":"Alpha"},{"id":"b","name":"Bravo"}]""")));

        StepVerifier.create(service.trending("Bengaluru", 5))
                .assertNext(result -> {
                    assertThat(result.source()).isEqualTo("orders");
                    assertThat(result.restaurants()).extracting(i -> i.restaurant().path("name").asText())
                            .containsExactly("Bravo", "Alpha");
                    assertThat(result.restaurants().get(0).orderCount()).isEqualTo(9);
                })
                .verifyComplete();
    }

    @Test
    void trendingFallsBackToCatalogueWhenOrderServiceIsDown() {
        when(downstream.orders(any())).thenReturn(Mono.error(
                new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "down")));
        when(downstream.merchant(any())).thenReturn(Mono.just(parse("""
                {"content":[{"id":"a","name":"Alpha"}],"page":0,"size":6,"totalElements":1,"totalPages":1}""")));

        StepVerifier.create(service.trending("Bengaluru", 6))
                .assertNext(result -> {
                    assertThat(result.source()).isEqualTo("catalogue");
                    assertThat(result.restaurants()).hasSize(1);
                })
                .verifyComplete();
    }
}
