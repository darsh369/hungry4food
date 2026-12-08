package com.sapient.hffapigateway.security;

public record AuthenticatedUser(String userId, String email, String role) {
}
