package com.sapient.hffapigateway.security;

import org.springframework.http.HttpMethod;
import org.springframework.http.server.PathContainer;
import org.springframework.stereotype.Component;
import org.springframework.web.util.pattern.PathPattern;
import org.springframework.web.util.pattern.PathPatternParser;

import java.util.List;

/**
 * Endpoints that can be called without a token. Everything else needs a valid access token.
 * Role checks (MERCHANT / ADMIN / CUSTOMER) are done by each service, which knows its own rules.
 */
@Component
public class PublicRoutes {

    private record Rule(HttpMethod method, PathPattern pattern) {
        boolean matches(HttpMethod m, PathContainer path) {
            return (method == null || method.equals(m)) && pattern.matches(path);
        }
    }

    /** Checked first: these look public by pattern but are not. */
    private final List<Rule> protectedExceptions = List.of(
            rule(HttpMethod.GET, "/api/v1/merchant/restaurants/me"),
            rule(HttpMethod.GET, "/api/v1/auth/me"));

    private final List<Rule> publicRules = List.of(
            rule(HttpMethod.POST, "/api/v1/auth/register"),
            rule(HttpMethod.POST, "/api/v1/auth/register/merchant"),
            rule(HttpMethod.POST, "/api/v1/auth/login"),
            rule(HttpMethod.POST, "/api/v1/auth/refresh"),
            rule(HttpMethod.POST, "/api/v1/auth/logout"),
            rule(HttpMethod.POST, "/api/v1/auth/otp/**"),
            rule(HttpMethod.POST, "/api/v1/auth/password/**"),
            rule(HttpMethod.GET, "/api/v1/merchant/restaurants"),
            rule(HttpMethod.GET, "/api/v1/merchant/restaurants/cities"),
            rule(HttpMethod.GET, "/api/v1/merchant/restaurants/batch"),
            rule(HttpMethod.GET, "/api/v1/merchant/restaurants/{id}"),
            rule(HttpMethod.GET, "/api/v1/merchant/restaurants/{id}/menu"),
            rule(HttpMethod.GET, "/api/v1/merchant/products/search"),
            rule(HttpMethod.GET, "/api/v1/merchant/images/**"),
            rule(HttpMethod.GET, "/api/v1/search/**"),
            rule(HttpMethod.GET, "/api/v1/orders/trending"),
            rule(HttpMethod.OPTIONS, "/**"),
            rule(null, "/fallback/**"),
            rule(HttpMethod.GET, "/actuator/health"),
            rule(HttpMethod.GET, "/swagger-ui.html"),
            rule(HttpMethod.GET, "/swagger-ui/**"),
            rule(HttpMethod.GET, "/webjars/**"),
            rule(HttpMethod.GET, "/v3/api-docs/**"),
            rule(HttpMethod.GET, "/docs/**"));

    public boolean isPublic(HttpMethod method, String path) {
        PathContainer container = PathContainer.parsePath(path);
        if (protectedExceptions.stream().anyMatch(r -> r.matches(method, container))) {
            return false;
        }
        return publicRules.stream().anyMatch(r -> r.matches(method, container));
    }

    private static Rule rule(HttpMethod method, String pattern) {
        return new Rule(method, PathPatternParser.defaultInstance.parse(pattern));
    }
}
