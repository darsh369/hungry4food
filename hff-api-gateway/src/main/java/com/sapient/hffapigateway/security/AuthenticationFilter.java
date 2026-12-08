package com.sapient.hffapigateway.security;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.Optional;

/**
 * Validates the access token once, at the edge, and passes the caller's identity to the
 * services as X-User-Id / X-User-Email / X-User-Role headers.
 *
 * Any X-User-* headers sent by the client are removed first, so they cannot be spoofed.
 * This only holds if the services are not reachable except through the gateway
 * (docker-compose and the k8s manifests do not expose them).
 */
@Component
public class AuthenticationFilter implements GlobalFilter, Ordered {

    public static final String USER_ID = "X-User-Id";
    public static final String USER_EMAIL = "X-User-Email";
    public static final String USER_ROLE = "X-User-Role";

    private final JwtVerifier jwtVerifier;
    private final PublicRoutes publicRoutes;

    public AuthenticationFilter(JwtVerifier jwtVerifier, PublicRoutes publicRoutes) {
        this.jwtVerifier = jwtVerifier;
        this.publicRoutes = publicRoutes;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        boolean isPublic = publicRoutes.isPublic(request.getMethod(), request.getPath().value());

        ServerHttpRequest.Builder builder = request.mutate().headers(h -> {
            h.remove(USER_ID);
            h.remove(USER_EMAIL);
            h.remove(USER_ROLE);
        });

        String header = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (header != null && header.startsWith("Bearer ")) {
            Optional<AuthenticatedUser> user = jwtVerifier.verify(header.substring(7).trim());
            if (user.isPresent()) {
                AuthenticatedUser u = user.get();
                builder.headers(h -> {
                    h.set(USER_ID, u.userId());
                    h.set(USER_EMAIL, u.email() == null ? "" : u.email());
                    h.set(USER_ROLE, u.role());
                });
            } else if (!isPublic) {
                return reject(exchange, "Invalid or expired token");
            }
        } else if (!isPublic) {
            return reject(exchange, "Authentication required");
        }

        return chain.filter(exchange.mutate().request(builder.build()).build());
    }

    private Mono<Void> reject(ServerWebExchange exchange, String message) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(HttpStatus.UNAUTHORIZED);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        String body = "{\"status\":401,\"message\":\"" + message + "\"}";
        DataBuffer buffer = response.bufferFactory().wrap(body.getBytes(StandardCharsets.UTF_8));
        return response.writeWith(Mono.just(buffer));
    }

    @Override
    public int getOrder() {
        // Run before routing / load balancing filters.
        return -100;
    }
}
