package com.sapient.hffapigateway.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class AuthenticationFilterTest {

    private static final String SECRET = "test-secret-test-secret-test-secret-123";
    private final AuthenticationFilter filter =
            new AuthenticationFilter(new JwtVerifier(SECRET), new PublicRoutes());

    private String token(String type, long ttlMillis) {
        return Jwts.builder()
                .issuer(JwtVerifier.ISSUER)
                .subject("user-1")
                .claim("email", "a@b.com")
                .claim("role", "CUSTOMER")
                .claim("type", type)
                .expiration(new Date(System.currentTimeMillis() + ttlMillis))
                .signWith(Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8)))
                .compact();
    }

    private ServerWebExchange run(MockServerHttpRequest request, AtomicReference<ServerWebExchange> forwarded) {
        MockServerWebExchange exchange = MockServerWebExchange.from(request);
        GatewayFilterChain chain = ex -> {
            forwarded.set(ex);
            return Mono.empty();
        };
        filter.filter(exchange, chain).block();
        return exchange;
    }

    @Test
    void validTokenAddsIdentityHeaders() {
        AtomicReference<ServerWebExchange> forwarded = new AtomicReference<>();
        run(MockServerHttpRequest.get("/api/v1/orders/me")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token("access", 60_000)).build(), forwarded);

        HttpHeaders headers = forwarded.get().getRequest().getHeaders();
        assertThat(headers.getFirst(AuthenticationFilter.USER_ID)).isEqualTo("user-1");
        assertThat(headers.getFirst(AuthenticationFilter.USER_ROLE)).isEqualTo("CUSTOMER");
    }

    @Test
    void spoofedHeadersAreRemovedOnPublicRoutes() {
        AtomicReference<ServerWebExchange> forwarded = new AtomicReference<>();
        run(MockServerHttpRequest.get("/api/v1/search/food")
                .header(AuthenticationFilter.USER_ROLE, "ADMIN").build(), forwarded);

        assertThat(forwarded.get().getRequest().getHeaders().containsKey(AuthenticationFilter.USER_ROLE)).isFalse();
    }

    @Test
    void protectedRouteWithoutTokenIs401() {
        AtomicReference<ServerWebExchange> forwarded = new AtomicReference<>();
        ServerWebExchange exchange = run(MockServerHttpRequest.get("/api/v1/orders/me").build(), forwarded);

        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(forwarded.get()).isNull();
    }

    @Test
    void expiredOrNonAccessTokenIsRejected() {
        AtomicReference<ServerWebExchange> forwarded = new AtomicReference<>();
        ServerWebExchange expired = run(MockServerHttpRequest.get("/api/v1/orders/me")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token("access", -1000)).build(), forwarded);
        assertThat(expired.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);

        ServerWebExchange wrongType = run(MockServerHttpRequest.get("/api/v1/orders/me")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token("refresh", 60_000)).build(), forwarded);
        assertThat(wrongType.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }
}
