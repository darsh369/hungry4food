package com.sapient.hfforderservice.web;

import org.springframework.http.HttpStatus;

import java.util.Arrays;

/** Identity from the gateway's X-User-* headers (the gateway strips any client-sent copies). */
public record Caller(String userId, String email, String role) {

    public static Caller require(String userId, String email, String role, String... allowedRoles) {
        if (userId == null || userId.isBlank() || role == null) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Authentication required");
        }
        if (allowedRoles.length > 0 && Arrays.stream(allowedRoles).noneMatch(role::equals)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "You are not allowed to do this");
        }
        return new Caller(userId, email, role);
    }

    public boolean is(String r) {
        return r.equals(role);
    }
}
