package com.sapient.hffsearchservice.service;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.circuitbreaker.ReactiveCircuitBreakerFactory;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.util.UriBuilder;
import reactor.core.publisher.Mono;

import java.net.URI;
import java.util.function.Function;

/** Calls to the merchant and order services, each wrapped in its own circuit breaker. */
@Component
public class Downstream {

    private final WebClient merchant;
    private final WebClient orders;
    private final ReactiveCircuitBreakerFactory<?, ?> breakers;

    public Downstream(@LoadBalanced WebClient.Builder builder,
                      ReactiveCircuitBreakerFactory<?, ?> breakers,
                      @Value("${app.merchant-url}") String merchantUrl,
                      @Value("${app.order-url}") String orderUrl) {
        this.merchant = builder.clone().baseUrl(merchantUrl).build();
        this.orders = builder.clone().baseUrl(orderUrl).build();
        this.breakers = breakers;
    }

    public Mono<JsonNode> merchant(Function<UriBuilder, URI> uri) {
        return call(merchant, uri, "merchant", "The restaurant service is unavailable");
    }

    public Mono<JsonNode> orders(Function<UriBuilder, URI> uri) {
        return call(orders, uri, "orders", "The order service is unavailable");
    }

    private Mono<JsonNode> call(WebClient client, Function<UriBuilder, URI> uri, String breaker, String downMessage) {
        Mono<JsonNode> request = client.get().uri(uri).retrieve()
                .onStatus(HttpStatusCode::is4xxClientError, resp -> Mono.just(
                        new ResponseStatusException(resp.statusCode(), "Invalid search request")))
                .bodyToMono(JsonNode.class);
        return breakers.create(breaker).run(request, error -> error instanceof ResponseStatusException rse
                ? Mono.error(rse)
                : Mono.error(new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, downMessage)));
    }
}
