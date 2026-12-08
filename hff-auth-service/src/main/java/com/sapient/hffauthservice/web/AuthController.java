package com.sapient.hffauthservice.web;

import com.sapient.hffauthservice.dto.AuthResponse;
import com.sapient.hffauthservice.dto.EmailRequest;
import com.sapient.hffauthservice.dto.LoginRequest;
import com.sapient.hffauthservice.dto.MessageResponse;
import com.sapient.hffauthservice.dto.RegisterRequest;
import com.sapient.hffauthservice.dto.ResetPasswordRequest;
import com.sapient.hffauthservice.dto.UserProfile;
import com.sapient.hffauthservice.dto.VerifyOtpRequest;
import com.sapient.hffauthservice.model.Role;
import com.sapient.hffauthservice.service.AuthService;
import com.sapient.hffauthservice.service.RefreshTokenService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    public static final String REFRESH_COOKIE = "hff_rt";
    private static final String COOKIE_PATH = "/api/v1/auth";

    private final AuthService auth;
    private final RefreshTokenService refreshTokens;
    private final boolean secureCookie;

    public AuthController(AuthService auth, RefreshTokenService refreshTokens,
                          @Value("${app.cookie.secure}") boolean secureCookie) {
        this.auth = auth;
        this.refreshTokens = refreshTokens;
        this.secureCookie = secureCookie;
    }

    @PostMapping("/register")
    public ResponseEntity<MessageResponse> registerCustomer(@Valid @RequestBody RegisterRequest req) {
        auth.register(req, Role.CUSTOMER);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new MessageResponse("Account created. Enter the code we emailed you to verify it."));
    }

    @PostMapping("/register/merchant")
    public ResponseEntity<MessageResponse> registerMerchant(@Valid @RequestBody RegisterRequest req) {
        auth.register(req, Role.MERCHANT);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new MessageResponse("Merchant account created. Enter the code we emailed you to verify it."));
    }

    @PostMapping("/otp/verify")
    public MessageResponse verify(@Valid @RequestBody VerifyOtpRequest req) {
        auth.verifyAccount(req.email(), req.otp());
        return new MessageResponse("Email verified. You can now log in.");
    }

    @PostMapping("/otp/resend")
    public MessageResponse resend(@Valid @RequestBody EmailRequest req) {
        auth.resendVerification(req.email());
        return new MessageResponse("If that account is waiting for verification, a new code has been sent.");
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest req) {
        return withCookie(auth.login(req.email(), req.password()));
    }

    @PostMapping("/refresh")
    public ResponseEntity<AuthResponse> refresh(
            @CookieValue(name = REFRESH_COOKIE, required = false) String refreshToken) {
        try {
            return withCookie(auth.refresh(refreshToken));
        } catch (ApiException e) {
            // Clear a dead cookie so the browser stops sending it.
            return ResponseEntity.status(e.getStatus())
                    .header(HttpHeaders.SET_COOKIE, cookie("", Duration.ZERO).toString())
                    .build();
        }
    }

    @PostMapping("/logout")
    public ResponseEntity<MessageResponse> logout(
            @CookieValue(name = REFRESH_COOKIE, required = false) String refreshToken) {
        auth.logout(refreshToken);
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie("", Duration.ZERO).toString())
                .body(new MessageResponse("Logged out"));
    }

    @PostMapping("/password/forgot")
    public MessageResponse forgotPassword(@Valid @RequestBody EmailRequest req) {
        auth.forgotPassword(req.email());
        return new MessageResponse("If an account exists for that email, a reset code has been sent.");
    }

    @PostMapping("/password/reset")
    public MessageResponse resetPassword(@Valid @RequestBody ResetPasswordRequest req) {
        auth.resetPassword(req);
        return new MessageResponse("Password updated. Please log in with your new password.");
    }

    /** X-User-Id is set by the API gateway after it verifies the access token. */
    @GetMapping("/me")
    public UserProfile me(@RequestHeader("X-User-Id") String userId) {
        return auth.profile(userId);
    }

    private ResponseEntity<AuthResponse> withCookie(AuthService.Session session) {
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie(session.refreshToken(), refreshTokens.ttl()).toString())
                .body(session.response());
    }

    private ResponseCookie cookie(String value, Duration maxAge) {
        return ResponseCookie.from(REFRESH_COOKIE, value)
                .httpOnly(true)
                .secure(secureCookie)
                .sameSite("Strict")
                .path(COOKIE_PATH)
                .maxAge(maxAge)
                .build();
    }
}
