package com.example.workflow.config;

import com.example.workflow.entity.User;
import com.example.workflow.entity.UserRole;
import com.example.workflow.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

@Component
public class BootstrapAdminInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(BootstrapAdminInitializer.class);
    private static final List<String> LEGACY_INSECURE_PASSWORDS = List.of(
            "Admin@12345",
            "admin",
            "password",
            "changeme"
    );

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AppProperties appProperties;

    public BootstrapAdminInitializer(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            AppProperties appProperties
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.appProperties = appProperties;
    }

    @Override
    @Transactional
    public void run(String... args) {
        AppProperties.BootstrapAdmin bootstrapAdmin = appProperties.getBootstrapAdmin();
        if (!bootstrapAdmin.isEnabled()) {
            return;
        }

        String username = bootstrapAdmin.getUsername().trim();
        String securePassword = bootstrapAdmin.getPassword().trim();
        User existingUser = userRepository.findByUsername(username).orElse(null);
        if (existingUser != null) {
            if (hasLegacyInsecurePassword(existingUser.getPassword())) {
                existingUser.setPassword(passwordEncoder.encode(securePassword));
                existingUser.setDisplayName(resolveDisplayName(bootstrapAdmin.getDisplayName()));
                existingUser.setRole(UserRole.ADMIN);
                userRepository.save(existingUser);
                log.warn("Bootstrap admin '{}' existed with an insecure password and has been rotated", username);
            } else {
                log.info("Bootstrap admin '{}' already exists", username);
            }
            return;
        }

        User admin = new User();
        admin.setUsername(username);
        admin.setPassword(passwordEncoder.encode(securePassword));
        admin.setDisplayName(resolveDisplayName(bootstrapAdmin.getDisplayName()));
        admin.setRole(UserRole.ADMIN);
        userRepository.save(admin);
        log.info("Bootstrap admin '{}' has been created", username);
    }

    private String resolveDisplayName(String displayName) {
        return StringUtils.hasText(displayName) ? displayName.trim() : "System Admin";
    }

    private boolean hasLegacyInsecurePassword(String encodedPassword) {
        return LEGACY_INSECURE_PASSWORDS.stream()
                .anyMatch(candidate -> passwordEncoder.matches(candidate, encodedPassword));
    }
}
