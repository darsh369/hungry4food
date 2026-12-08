package com.sapient.hffauthservice.config;

import com.sapient.hffauthservice.model.Role;
import com.sapient.hffauthservice.model.User;
import com.sapient.hffauthservice.repo.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.Instant;

/**
 * Demo accounts for local runs: customer@hff.local and merchant1..6@hff.local.
 * The merchant ids match the restaurants seeded by hff-merchant-service.
 * Disable with SEED_DEMO_DATA=false (always disable in a real deployment).
 */
@Component
@ConditionalOnProperty(name = "app.seed-demo-data", havingValue = "true")
public class DemoUserSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoUserSeeder.class);

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final String password;

    public DemoUserSeeder(UserRepository users, PasswordEncoder encoder,
                          @Value("${app.demo-password}") String password) {
        this.users = users;
        this.encoder = encoder;
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (users.existsByEmail("customer@hff.local")) {
            return;
        }
        String hash = encoder.encode(password);
        save("demo-customer-1", "customer@hff.local", "Demo", "Customer", Role.CUSTOMER, hash);
        for (int i = 1; i <= 6; i++) {
            save("demo-merchant-" + i, "merchant" + i + "@hff.local", "Merchant", String.valueOf(i), Role.MERCHANT, hash);
        }
        log.info("Seeded demo users (customer@hff.local, merchant1..6@hff.local)");
    }

    private void save(String id, String email, String first, String last, Role role, String hash) {
        User u = new User();
        u.setId(id);
        u.setEmail(email);
        u.setFirstName(first);
        u.setLastName(last);
        u.setPhoneNumber("9876543210");
        u.setRole(role);
        u.setPasswordHash(hash);
        u.setActive(true);
        u.setCreatedAt(Instant.now());
        u.setUpdatedAt(Instant.now());
        users.save(u);
    }
}
