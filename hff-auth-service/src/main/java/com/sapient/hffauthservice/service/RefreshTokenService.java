package com.sapient.hffauthservice.service;

import com.sapient.hffauthservice.model.RefreshToken;
import com.sapient.hffauthservice.repo.RefreshTokenRepository;
import com.sapient.hffauthservice.web.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;

/** Opaque refresh tokens, one per device, rotated on every use. */
@Service
public class RefreshTokenService {

    private final RefreshTokenRepository repo;
    private final SecureRandom random;
    private final Clock clock;
    private final Duration ttl;

    public RefreshTokenService(RefreshTokenRepository repo, SecureRandom random, Clock clock,
                               @Value("${app.jwt.refresh-token-days}") long refreshTokenDays) {
        this.repo = repo;
        this.random = random;
        this.clock = clock;
        this.ttl = Duration.ofDays(refreshTokenDays);
    }

    /** Returns the raw token (to put in the cookie). Only its hash is saved. */
    public String create(String userId) {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String raw = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        RefreshToken token = new RefreshToken();
        token.setUserId(userId);
        token.setTokenHash(hash(raw));
        token.setCreatedAt(Instant.now(clock));
        token.setExpiresAt(Instant.now(clock).plus(ttl));
        repo.save(token);
        return raw;
    }

    /** Validates and deletes the old token. The caller then issues a new one (rotation). */
    public String consume(String raw) {
        if (raw == null || raw.isBlank()) {
            throw sessionExpired();
        }
        RefreshToken token = repo.findByTokenHash(hash(raw)).orElseThrow(this::sessionExpired);
        repo.delete(token);
        if (token.getExpiresAt().isBefore(Instant.now(clock))) {
            throw sessionExpired();
        }
        return token.getUserId();
    }

    public void revoke(String raw) {
        if (raw != null && !raw.isBlank()) {
            repo.findByTokenHash(hash(raw)).ifPresent(repo::delete);
        }
    }

    public void revokeAll(String userId) {
        repo.deleteByUserId(userId);
    }

    public Duration ttl() {
        return ttl;
    }

    private ApiException sessionExpired() {
        return new ApiException(HttpStatus.UNAUTHORIZED, "SESSION_EXPIRED", "Session expired. Please log in again.");
    }

    static String hash(String raw) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(raw.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
