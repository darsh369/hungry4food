package com.sapient.hffauthservice.service;

import com.sapient.hffauthservice.model.OtpPurpose;
import com.sapient.hffauthservice.model.User;
import com.sapient.hffauthservice.repo.UserRepository;
import com.sapient.hffauthservice.web.ApiException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

/**
 * 6-digit OTPs from SecureRandom, stored hashed, valid for 5 minutes, at most 5 guesses,
 * and at most one email per minute per account.
 */
@Service
public class OtpService {

    private static final Logger log = LoggerFactory.getLogger(OtpService.class);

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final OtpSender sender;
    private final SecureRandom random;
    private final Clock clock;
    private final Duration validity;
    private final int maxAttempts;
    private final Duration resendCooldown;

    public OtpService(UserRepository users, PasswordEncoder encoder, OtpSender sender,
                      SecureRandom random, Clock clock,
                      @Value("${app.otp.validity-minutes}") long validityMinutes,
                      @Value("${app.otp.max-attempts}") int maxAttempts,
                      @Value("${app.otp.resend-cooldown-seconds}") long resendCooldownSeconds) {
        this.users = users;
        this.encoder = encoder;
        this.sender = sender;
        this.random = random;
        this.clock = clock;
        this.validity = Duration.ofMinutes(validityMinutes);
        this.maxAttempts = maxAttempts;
        this.resendCooldown = Duration.ofSeconds(resendCooldownSeconds);
    }

    public void issue(User user, OtpPurpose purpose) {
        Instant now = Instant.now(clock);
        if (user.getOtpLastSentAt() != null && user.getOtpLastSentAt().plus(resendCooldown).isAfter(now)) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "OTP_COOLDOWN",
                    "Please wait a minute before requesting another code");
        }
        String otp = String.format("%06d", random.nextInt(1_000_000));
        user.setOtpHash(encoder.encode(otp));
        user.setOtpPurpose(purpose);
        user.setOtpExpiresAt(now.plus(validity));
        user.setOtpAttempts(0);
        user.setOtpLastSentAt(now);
        users.save(user);
        try {
            sender.send(user.getEmail(), otp, purpose);
        } catch (RuntimeException e) {
            log.error("Could not send OTP email to {}", user.getEmail(), e);
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "OTP_SEND_FAILED",
                    "We could not send the code right now. Please try again.");
        }
    }

    /** Throws if the code is wrong, expired or out of attempts. Clears the OTP on success. */
    public void verify(User user, OtpPurpose purpose, String otp) {
        if (user.getOtpHash() == null || user.getOtpPurpose() != purpose) {
            throw invalid();
        }
        if (user.getOtpExpiresAt() == null || user.getOtpExpiresAt().isBefore(Instant.now(clock))) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "OTP_EXPIRED", "This code has expired. Request a new one.");
        }
        if (user.getOtpAttempts() >= maxAttempts) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "OTP_LOCKED",
                    "Too many wrong attempts. Request a new code.");
        }
        if (!encoder.matches(otp, user.getOtpHash())) {
            user.setOtpAttempts(user.getOtpAttempts() + 1);
            users.save(user);
            throw invalid();
        }
        user.clearOtp();
        users.save(user);
    }

    private ApiException invalid() {
        return new ApiException(HttpStatus.BAD_REQUEST, "OTP_INVALID", "Invalid code");
    }
}
