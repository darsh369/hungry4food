package com.sapient.hffauthservice.service;

import com.sapient.hffauthservice.dto.RegisterRequest;
import com.sapient.hffauthservice.model.OtpPurpose;
import com.sapient.hffauthservice.model.Role;
import com.sapient.hffauthservice.model.User;
import com.sapient.hffauthservice.repo.UserRepository;
import com.sapient.hffauthservice.web.ApiException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Clock;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AuthServiceTest {

    private UserRepository users;
    private OtpService otp;
    private RefreshTokenService refreshTokens;
    private final PasswordEncoder encoder = new BCryptPasswordEncoder(4);
    private AuthService auth;

    @BeforeEach
    void setUp() {
        users = mock(UserRepository.class);
        otp = mock(OtpService.class);
        refreshTokens = mock(RefreshTokenService.class);
        JwtService jwt = new JwtService("unit-test-secret-unit-test-secret-1234", 15, Clock.systemUTC());
        auth = new AuthService(users, encoder, otp, jwt, refreshTokens, Clock.systemUTC());
        when(users.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    private RegisterRequest request() {
        return new RegisterRequest("Asha", "Rao", " Asha@Example.com ", "Secret123", "9876543210");
    }

    @Test
    void registerCreatesInactiveUserWithRoleFromEndpointAndSendsOtp() {
        when(users.findByEmail("asha@example.com")).thenReturn(Optional.empty());

        auth.register(request(), Role.MERCHANT);

        verify(otp).issue(org.mockito.ArgumentMatchers.argThat(u ->
                u.getRole() == Role.MERCHANT && !u.isActive()
                        && u.getEmail().equals("asha@example.com")
                        && !u.getPasswordHash().equals("Secret123")), org.mockito.ArgumentMatchers.eq(OtpPurpose.VERIFY_ACCOUNT));
    }

    @Test
    void registeringAnActiveEmailIsAConflict() {
        User existing = new User();
        existing.setActive(true);
        when(users.findByEmail("asha@example.com")).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> auth.register(request(), Role.CUSTOMER))
                .isInstanceOf(ApiException.class)
                .extracting(e -> ((ApiException) e).getStatus()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void unverifiedUserCannotLogIn() {
        User user = new User();
        user.setPasswordHash(encoder.encode("Secret123"));
        user.setActive(false);
        when(users.findByEmail("asha@example.com")).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> auth.login("asha@example.com", "Secret123"))
                .isInstanceOf(ApiException.class)
                .extracting(e -> ((ApiException) e).getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void wrongPasswordIs401() {
        User user = new User();
        user.setPasswordHash(encoder.encode("Secret123"));
        user.setActive(true);
        when(users.findByEmail("asha@example.com")).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> auth.login("asha@example.com", "nope"))
                .isInstanceOf(ApiException.class)
                .extracting(e -> ((ApiException) e).getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void successfulLoginReturnsTokensAndProfile() {
        User user = new User();
        user.setId("u1");
        user.setEmail("asha@example.com");
        user.setFirstName("Asha");
        user.setRole(Role.CUSTOMER);
        user.setPasswordHash(encoder.encode("Secret123"));
        user.setActive(true);
        when(users.findByEmail("asha@example.com")).thenReturn(Optional.of(user));
        when(refreshTokens.create("u1")).thenReturn("raw-refresh");

        AuthService.Session session = auth.login("asha@example.com", "Secret123");

        assertThat(session.refreshToken()).isEqualTo("raw-refresh");
        assertThat(session.response().accessToken()).isNotBlank();
        assertThat(session.response().user().role()).isEqualTo("CUSTOMER");
    }

    @Test
    void forgotPasswordIsSilentForUnknownEmails() {
        when(users.findByEmail(anyString())).thenReturn(Optional.empty());
        auth.forgotPassword("ghost@example.com");
        verify(otp, never()).issue(any(), any());
    }
}
