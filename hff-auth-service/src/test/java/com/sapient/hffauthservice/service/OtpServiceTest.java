package com.sapient.hffauthservice.service;

import com.sapient.hffauthservice.model.OtpPurpose;
import com.sapient.hffauthservice.model.User;
import com.sapient.hffauthservice.repo.UserRepository;
import com.sapient.hffauthservice.web.ApiException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class OtpServiceTest {

    private final Instant now = Instant.parse("2026-01-01T10:00:00Z");
    private UserRepository users;
    private OtpSender sender;
    private User user;

    @BeforeEach
    void setUp() {
        users = mock(UserRepository.class);
        sender = mock(OtpSender.class);
        user = new User();
        user.setEmail("a@b.com");
    }

    private OtpService service(Instant at) {
        return new OtpService(users, new BCryptPasswordEncoder(4), sender, new SecureRandom(),
                Clock.fixed(at, ZoneOffset.UTC), 5, 5, 60);
    }

    private String issueAndCapture() {
        service(now).issue(user, OtpPurpose.VERIFY_ACCOUNT);
        ArgumentCaptor<String> otp = ArgumentCaptor.forClass(String.class);
        verify(sender).send(eq("a@b.com"), otp.capture(), any());
        return otp.getValue();
    }

    @Test
    void issuesSixDigitCodeAndStoresOnlyItsHash() {
        String otp = issueAndCapture();
        assertThat(otp).matches("\\d{6}");
        assertThat(user.getOtpHash()).isNotEqualTo(otp).startsWith("$2");
    }

    @Test
    void correctCodeVerifiesAndClearsOtp() {
        String otp = issueAndCapture();
        service(now.plusSeconds(30)).verify(user, OtpPurpose.VERIFY_ACCOUNT, otp);
        assertThat(user.getOtpHash()).isNull();
    }

    @Test
    void expiredCodeIsRejected() {
        String otp = issueAndCapture();
        assertThatThrownBy(() -> service(now.plus(Duration.ofMinutes(6))).verify(user, OtpPurpose.VERIFY_ACCOUNT, otp))
                .isInstanceOf(ApiException.class).hasMessageContaining("expired");
    }

    @Test
    void locksAfterFiveWrongGuesses() {
        String otp = issueAndCapture();
        OtpService svc = service(now.plusSeconds(10));
        String wrong = otp.equals("000000") ? "111111" : "000000";
        for (int i = 0; i < 5; i++) {
            assertThatThrownBy(() -> svc.verify(user, OtpPurpose.VERIFY_ACCOUNT, wrong)).isInstanceOf(ApiException.class);
        }
        // Even the right code is refused now.
        assertThatThrownBy(() -> svc.verify(user, OtpPurpose.VERIFY_ACCOUNT, otp))
                .isInstanceOf(ApiException.class)
                .extracting(e -> ((ApiException) e).getStatus()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
    }

    @Test
    void codeForOnePurposeCannotBeUsedForAnother() {
        String otp = issueAndCapture();
        assertThatThrownBy(() -> service(now).verify(user, OtpPurpose.RESET_PASSWORD, otp))
                .isInstanceOf(ApiException.class);
    }

    @Test
    void resendWithinCooldownIsRefused() {
        issueAndCapture();
        assertThatThrownBy(() -> service(now.plusSeconds(20)).issue(user, OtpPurpose.VERIFY_ACCOUNT))
                .isInstanceOf(ApiException.class)
                .extracting(e -> ((ApiException) e).getStatus()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
    }
}
