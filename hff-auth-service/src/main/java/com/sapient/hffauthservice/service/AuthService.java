package com.sapient.hffauthservice.service;

import com.sapient.hffauthservice.dto.AuthResponse;
import com.sapient.hffauthservice.dto.RegisterRequest;
import com.sapient.hffauthservice.dto.ResetPasswordRequest;
import com.sapient.hffauthservice.dto.UserProfile;
import com.sapient.hffauthservice.model.OtpPurpose;
import com.sapient.hffauthservice.model.Role;
import com.sapient.hffauthservice.model.User;
import com.sapient.hffauthservice.repo.UserRepository;
import com.sapient.hffauthservice.web.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.Optional;

@Service
public class AuthService {

    /** Result of login/refresh: the response body plus the raw refresh token for the cookie. */
    public record Session(AuthResponse response, String refreshToken) {
    }

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final OtpService otpService;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokens;
    private final Clock clock;

    public AuthService(UserRepository users, PasswordEncoder encoder, OtpService otpService,
                       JwtService jwtService, RefreshTokenService refreshTokens, Clock clock) {
        this.users = users;
        this.encoder = encoder;
        this.otpService = otpService;
        this.jwtService = jwtService;
        this.refreshTokens = refreshTokens;
        this.clock = clock;
    }

    /**
     * Creates an inactive account and emails a verification code. The role comes from the
     * endpoint (customer or merchant sign-up), never from the request body.
     */
    public void register(RegisterRequest req, Role role) {
        String email = normalize(req.email());
        Optional<User> existing = users.findByEmail(email);
        if (existing.isPresent() && existing.get().isActive()) {
            throw new ApiException(HttpStatus.CONFLICT, "EMAIL_TAKEN", "An account with this email already exists");
        }
        // An unverified sign-up can be restarted; the account still needs the emailed code to activate.
        User user = existing.orElseGet(User::new);
        Instant now = Instant.now(clock);
        user.setEmail(email);
        user.setFirstName(req.firstName().trim());
        user.setLastName(req.lastName().trim());
        user.setPhoneNumber(req.phoneNumber());
        user.setPasswordHash(encoder.encode(req.password()));
        user.setRole(role);
        user.setActive(false);
        if (user.getCreatedAt() == null) {
            user.setCreatedAt(now);
        }
        user.setUpdatedAt(now);
        users.save(user);
        otpService.issue(user, OtpPurpose.VERIFY_ACCOUNT);
    }

    public void verifyAccount(String email, String otp) {
        User user = users.findByEmail(normalize(email))
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "OTP_INVALID", "Invalid code"));
        if (user.isActive()) {
            throw new ApiException(HttpStatus.CONFLICT, "ALREADY_VERIFIED", "This account is already verified. Please log in.");
        }
        otpService.verify(user, OtpPurpose.VERIFY_ACCOUNT, otp);
        user.setActive(true);
        user.setUpdatedAt(Instant.now(clock));
        users.save(user);
    }

    /** Silent if the account does not exist or is already active, so emails cannot be enumerated. */
    public void resendVerification(String email) {
        users.findByEmail(normalize(email))
                .filter(u -> !u.isActive())
                .ifPresent(u -> otpService.issue(u, OtpPurpose.VERIFY_ACCOUNT));
    }

    public Session login(String email, String password) {
        User user = users.findByEmail(normalize(email))
                .filter(u -> encoder.matches(password, u.getPasswordHash()))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "BAD_CREDENTIALS",
                        "Invalid email or password"));
        if (!user.isActive()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "ACCOUNT_NOT_VERIFIED",
                    "Please verify your email before logging in");
        }
        return newSession(user);
    }

    public Session refresh(String rawRefreshToken) {
        String userId = refreshTokens.consume(rawRefreshToken);
        User user = users.findById(userId)
                .filter(User::isActive)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "SESSION_EXPIRED",
                        "Session expired. Please log in again."));
        return newSession(user);
    }

    public void logout(String rawRefreshToken) {
        refreshTokens.revoke(rawRefreshToken);
    }

    /** Always succeeds from the caller's point of view, so it cannot be used to discover accounts. */
    public void forgotPassword(String email) {
        users.findByEmail(normalize(email))
                .filter(User::isActive)
                .ifPresent(u -> {
                    try {
                        otpService.issue(u, OtpPurpose.RESET_PASSWORD);
                    } catch (ApiException e) {
                        if (e.getStatus() != HttpStatus.TOO_MANY_REQUESTS) {
                            throw e;
                        }
                    }
                });
    }

    public void resetPassword(ResetPasswordRequest req) {
        User user = users.findByEmail(normalize(req.email()))
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "OTP_INVALID", "Invalid code"));
        otpService.verify(user, OtpPurpose.RESET_PASSWORD, req.otp());
        user.setPasswordHash(encoder.encode(req.newPassword()));
        user.setUpdatedAt(Instant.now(clock));
        users.save(user);
        // Changing the password logs out every device.
        refreshTokens.revokeAll(user.getId());
    }

    public UserProfile profile(String userId) {
        return users.findById(userId).map(UserProfile::from)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "User not found"));
    }

    private Session newSession(User user) {
        String accessToken = jwtService.generateAccessToken(user);
        String refreshToken = refreshTokens.create(user.getId());
        return new Session(new AuthResponse(accessToken, jwtService.accessTokenTtlSeconds(), UserProfile.from(user)),
                refreshToken);
    }

    private static String normalize(String email) {
        return email == null ? "" : email.trim().toLowerCase();
    }
}
