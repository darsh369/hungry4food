package com.sapient.hffapigateway.security;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;

import static org.assertj.core.api.Assertions.assertThat;

class PublicRoutesTest {

    private final PublicRoutes routes = new PublicRoutes();

    @Test
    void authEndpointsArePublic() {
        assertThat(routes.isPublic(HttpMethod.POST, "/api/v1/auth/login")).isTrue();
        assertThat(routes.isPublic(HttpMethod.POST, "/api/v1/auth/otp/verify")).isTrue();
        assertThat(routes.isPublic(HttpMethod.POST, "/api/v1/auth/password/reset")).isTrue();
    }

    @Test
    void profileEndpointsNeedAToken() {
        assertThat(routes.isPublic(HttpMethod.GET, "/api/v1/auth/me")).isFalse();
        assertThat(routes.isPublic(HttpMethod.GET, "/api/v1/merchant/restaurants/me")).isFalse();
    }

    @Test
    void browsingIsPublicButWritingIsNot() {
        assertThat(routes.isPublic(HttpMethod.GET, "/api/v1/merchant/restaurants/abc123/menu")).isTrue();
        assertThat(routes.isPublic(HttpMethod.GET, "/api/v1/search/food")).isTrue();
        assertThat(routes.isPublic(HttpMethod.POST, "/api/v1/merchant/products")).isFalse();
        assertThat(routes.isPublic(HttpMethod.POST, "/api/v1/merchant/restaurants")).isFalse();
    }

    @Test
    void ordersNeedATokenExceptTrending() {
        assertThat(routes.isPublic(HttpMethod.GET, "/api/v1/orders/trending")).isTrue();
        assertThat(routes.isPublic(HttpMethod.GET, "/api/v1/orders/me")).isFalse();
        assertThat(routes.isPublic(HttpMethod.POST, "/api/v1/orders")).isFalse();
        assertThat(routes.isPublic(HttpMethod.GET, "/api/v1/orders/admin/stats")).isFalse();
    }
}
