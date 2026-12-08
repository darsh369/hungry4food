package com.sapient.hffauthservice.config;

import com.sapient.hffauthservice.model.Role;
import com.sapient.hffauthservice.model.User;
import com.sapient.hffauthservice.repo.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.time.Clock;
import java.time.Instant;

/** ADMIN accounts cannot be self-registered; the first one is created from env vars on startup. */
@Component
public class AdminSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminSeeder.class);

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final Clock clock;
    private final String email;
    private final String password;

    public AdminSeeder(UserRepository users, PasswordEncoder encoder, Clock clock,
                       @Value("${app.admin.email:}") String email,
                       @Value("${app.admin.password:}") String password) {
        this.users = users;
        this.encoder = encoder;
        this.clock = clock;
        this.email = email;
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!StringUtils.hasText(email) || !StringUtils.hasText(password)) {
            log.info("ADMIN_EMAIL / ADMIN_PASSWORD not set - no admin account seeded");
            return;
        }
        String normalized = email.trim().toLowerCase();
        if (users.existsByEmail(normalized)) {
            return;
        }
        User admin = new User();
        admin.setEmail(normalized);
        admin.setFirstName("Admin");
        admin.setLastName("HFF");
        admin.setPasswordHash(encoder.encode(password));
        admin.setRole(Role.ADMIN);
        admin.setActive(true);
        admin.setCreatedAt(Instant.now(clock));
        admin.setUpdatedAt(Instant.now(clock));
        users.save(admin);
        log.info("Seeded admin account {}", normalized);
    }
}
