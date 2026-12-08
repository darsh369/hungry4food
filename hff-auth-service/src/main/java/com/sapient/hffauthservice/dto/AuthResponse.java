package com.sapient.hffauthservice.dto;

/**
 * The refresh token is NOT in the body - it is sent as an HttpOnly cookie that JavaScript cannot read.
 */
public record AuthResponse(String accessToken, long expiresInSeconds, UserProfile user) {
}
