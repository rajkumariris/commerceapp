package com.commerce.commerceapp.identity.internal.services;

import com.commerce.commerceapp.identity.RoleName;
import com.commerce.commerceapp.identity.internal.models.Role;
import com.commerce.commerceapp.identity.internal.models.User;
import com.commerce.commerceapp.identity.internal.repositories.RoleRepository;
import com.commerce.commerceapp.identity.internal.repositories.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;
import java.util.UUID;

@Component
public class AdminBootstrapInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrapInitializer.class);

    private final BootstrapAdminProperties properties;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    public AdminBootstrapInitializer(
            BootstrapAdminProperties properties,
            UserRepository userRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.properties = properties;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!properties.isConfigured()) {
            return;
        }

        String normalizedEmail = User.normalizeEmail(properties.email());
        if (userRepository.existsByEmail(normalizedEmail)) {
            return;
        }

        Role adminRole = roleRepository.findByName(RoleName.ADMIN)
                .orElseThrow(() -> new IllegalStateException("ADMIN role is missing from database"));

        String fullName = (properties.fullName() == null || properties.fullName().isBlank())
                ? "Platform Admin"
                : properties.fullName().trim();

        User admin = new User(
                UUID.randomUUID(),
                normalizedEmail,
                passwordEncoder.encode(properties.password()),
                fullName,
                true,
                Set.of(adminRole)
        );
        userRepository.save(admin);
        log.info("Bootstrapped initial ADMIN user: {}", normalizedEmail);
    }
}
