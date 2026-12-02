package com.server.TIMS.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

@Component
public class ProductionConfigValidator {
    private final Environment environment;
    private final String jwtSecret;

    public ProductionConfigValidator(Environment environment,
                                     @Value("${app.security.jwt-secret:}") String jwtSecret) {
        this.environment = environment;
        this.jwtSecret = jwtSecret;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void validate() {
        String profiles = String.join(",", environment.getActiveProfiles());
        boolean production = profiles.contains("prod");
        if (production) {
            if (jwtSecret.isBlank()
                || "change-this-development-secret-to-a-256-bit-value".equals(jwtSecret)
                || jwtSecret.length() < 32) {
                throw new IllegalStateException("A production JWT secret of at least 32 characters is required");
            }
            if (!environment.containsProperty("spring.datasource.url")
                || !environment.containsProperty("app.bootstrap.admin-email")
                || !environment.containsProperty("app.bootstrap.admin-password")) {
                throw new IllegalStateException("Production database and bootstrap administrator configuration is required");
            }
        }
    }
}
