package com.bms.backend.config;

import com.bms.backend.entity.User;
import com.bms.backend.model.UserRole;
import com.bms.backend.model.UserStatus;
import com.bms.backend.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Production-only administrator bootstrapper.
 *
 * Ensures an initial ADMIN account exists in production without shipping a static
 * default password in SQL seed files. Never resets or overwrites an existing admin.
 */
@Component
@Profile("prod")
public class AdminBootstrapRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrapRunner.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final String adminInitialPassword;

    public AdminBootstrapRunner(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            @Value("${admin.initial-password:}") String adminInitialPassword) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminInitialPassword = adminInitialPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (userRepository.existsByRole(UserRole.ADMIN)) {
            log.info("[BOOTSTRAP] Production administrator account already exists; skipping bootstrap.");
            return;
        }

        if (adminInitialPassword == null || adminInitialPassword.trim().isEmpty()) {
            throw new IllegalStateException(
                    "CRITICAL: No administrator account exists in production and ADMIN_INITIAL_PASSWORD is missing or blank.");
        }

        if (userRepository.existsByUsername("admin")) {
            throw new IllegalStateException(
                    "CRITICAL: Cannot bootstrap administrator because username 'admin' is already taken by a non-admin account.");
        }

        String bcryptHash = passwordEncoder.encode(adminInitialPassword);

        User admin = new User(
                "admin",
                bcryptHash,
                "",
                UserRole.ADMIN,
                "System Administrator",
                "admin@bms-bank.com"
        );
        admin.setPhone("+1-555-0100");
        admin.setGovernmentId("GOV-ADMIN-001");
        admin.setAddress("ABMS Corporate HQ, Suite 100");
        admin.setStatus(UserStatus.ACTIVE);

        userRepository.save(admin);
        log.info("[BOOTSTRAP] Initial production administrator account created securely.");
    }
}
