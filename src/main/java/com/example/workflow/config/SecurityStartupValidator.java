package com.example.workflow.config;

import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.Set;

@Component
public class SecurityStartupValidator {

    private static final Set<String> INSECURE_JWT_SECRETS = Set.of(
            "0123456789abcdefghijklmnopqrstuvwxyz0123456789",
            "changeme",
            "default-secret",
            "secret"
    );

    private static final Set<String> INSECURE_BOOTSTRAP_PASSWORDS = Set.of(
            "Admin@12345",
            "admin",
            "password",
            "changeme"
    );

    private final AppProperties appProperties;

    public SecurityStartupValidator(AppProperties appProperties) {
        this.appProperties = appProperties;
    }

    @PostConstruct
    public void validate() {
        validateJwtSecret();
        validateBootstrapAdmin();
    }

    private void validateJwtSecret() {
        String secret = trim(appProperties.getJwt().getSecret());
        if (!StringUtils.hasText(secret)) {
            throw new IllegalStateException("JWT_SECRET must be configured before the application can start");
        }
        if (secret.length() < 32) {
            throw new IllegalStateException("JWT_SECRET must contain at least 32 characters");
        }
        if (INSECURE_JWT_SECRETS.contains(secret)) {
            throw new IllegalStateException("JWT_SECRET uses a known insecure default and must be replaced");
        }
    }

    private void validateBootstrapAdmin() {
        AppProperties.BootstrapAdmin bootstrapAdmin = appProperties.getBootstrapAdmin();
        if (!bootstrapAdmin.isEnabled()) {
            return;
        }

        if (!StringUtils.hasText(trim(bootstrapAdmin.getUsername()))) {
            throw new IllegalStateException("BOOTSTRAP_ADMIN_USERNAME must be set when bootstrap admin is enabled");
        }

        String password = trim(bootstrapAdmin.getPassword());
        if (!StringUtils.hasText(password)) {
            throw new IllegalStateException("BOOTSTRAP_ADMIN_PASSWORD must be set when bootstrap admin is enabled");
        }
        if (password.length() < 12) {
            throw new IllegalStateException("BOOTSTRAP_ADMIN_PASSWORD must contain at least 12 characters");
        }
        if (INSECURE_BOOTSTRAP_PASSWORDS.contains(password)) {
            throw new IllegalStateException("BOOTSTRAP_ADMIN_PASSWORD uses a known insecure default and must be replaced");
        }
    }

    private String trim(String value) {
        return value == null ? null : value.trim();
    }
}
