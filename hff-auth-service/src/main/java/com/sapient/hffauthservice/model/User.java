package com.sapient.hffauthservice.model;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "users")
@Getter
@Setter
@NoArgsConstructor
public class User {

    @Id
    private String id;

    private String firstName;
    private String lastName;

    @Indexed(unique = true)
    private String email;

    /** BCrypt hash - the plain password is never stored. */
    private String passwordHash;

    private String phoneNumber;
    private Role role;

    /** False until the email OTP is verified. Inactive users cannot log in. */
    private boolean active;

    // One pending OTP at a time. Only its hash is stored.
    private String otpHash;
    private OtpPurpose otpPurpose;
    private Instant otpExpiresAt;
    private int otpAttempts;
    private Instant otpLastSentAt;

    private Instant createdAt;
    private Instant updatedAt;

    public void clearOtp() {
        this.otpHash = null;
        this.otpPurpose = null;
        this.otpExpiresAt = null;
        this.otpAttempts = 0;
    }
}
