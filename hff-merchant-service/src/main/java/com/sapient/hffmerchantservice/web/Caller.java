package com.sapient.hffmerchantservice.web;

import org.springframework.http.HttpStatus;

/**
 * The caller's identity, taken from the X-User-* headers that the API gateway sets after verifying
 * the access token. The gateway strips these headers from incoming requests, so they cannot be forged.
 */
public record Caller(String userId, String role) {

    public static Caller requireRole(String userId, String role, String requiredRole) {
        if (userId == null || userId.isBlank() || role == null) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Authentication required");
        }
        if (!requiredRole.equals(role)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "This action needs a " + requiredRole.toLowerCase() + " account");
        }
        return new Caller(userId, role);
    }
}
