package com.example.workflow.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.context.ConfigurationPropertiesAutoConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import static org.assertj.core.api.Assertions.assertThat;

class SecurityStartupValidatorTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(ConfigurationPropertiesAutoConfiguration.class))
            .withUserConfiguration(TestConfiguration.class);

    @Test
    void shouldFailWhenJwtSecretUsesInsecureDefault() {
        contextRunner
                .withPropertyValues(
                        "app.jwt.secret=0123456789abcdefghijklmnopqrstuvwxyz0123456789",
                        "app.bootstrap-admin.enabled=false"
                )
                .run(context -> {
                    assertThat(context).hasFailed();
                    assertThat(context.getStartupFailure())
                            .hasRootCauseMessage("JWT_SECRET uses a known insecure default and must be replaced");
                });
    }

    @Test
    void shouldFailWhenBootstrapAdminUsesWeakPassword() {
        contextRunner
                .withPropertyValues(
                        "app.jwt.secret=secure-jwt-secret-value-for-startup-validation-123456",
                        "app.bootstrap-admin.enabled=true",
                        "app.bootstrap-admin.username=admin",
                        "app.bootstrap-admin.password=Admin@12345"
                )
                .run(context -> {
                    assertThat(context).hasFailed();
                    assertThat(context.getStartupFailure())
                            .hasRootCauseMessage("BOOTSTRAP_ADMIN_PASSWORD must contain at least 12 characters");
                });
    }

    @Test
    void shouldStartWhenSecretAndBootstrapAdminCredentialsAreStrong() {
        contextRunner
                .withPropertyValues(
                        "app.jwt.secret=secure-jwt-secret-value-for-startup-validation-123456",
                        "app.bootstrap-admin.enabled=true",
                        "app.bootstrap-admin.username=admin",
                        "app.bootstrap-admin.password=SuperSecureAdmin123!"
                )
                .run(context -> assertThat(context).hasNotFailed());
    }

    @Configuration(proxyBeanMethods = false)
    @EnableConfigurationProperties(AppProperties.class)
    static class TestConfiguration {

        @Bean
        SecurityStartupValidator securityStartupValidator(AppProperties appProperties) {
            return new SecurityStartupValidator(appProperties);
        }
    }
}
