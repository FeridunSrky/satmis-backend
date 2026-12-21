package com.satmis.config;

import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.ConfigurableEnvironment;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

// Spring keeps an unresolved ${VAR} as literal text, so a missing variable would only surface later
// as a misleading error (e.g. "password authentication failed"). Failing here names the variable.
public class RequiredEnvironmentInitializer implements ApplicationContextInitializer<ConfigurableApplicationContext> {

    private static final Map<String, List<String>> REQUIRED_BY_PROFILE = Map.of(
            "dev", List.of("JWT_SECRET", "DB_PASSWORD", "STORAGE_ACCESS_KEY", "STORAGE_SECRET_KEY"),
            "prod", List.of("JWT_SECRET", "DB_URL", "DB_USERNAME", "DB_PASSWORD", "CORS_ALLOWED_ORIGINS",
                    "MAIL_HOST", "MAIL_USERNAME", "MAIL_PASSWORD", "MAIL_FROM", "FRONTEND_BASE_URL",
                    "STORAGE_ENDPOINT", "STORAGE_BUCKET", "STORAGE_ACCESS_KEY", "STORAGE_SECRET_KEY",
                    "STORAGE_PUBLIC_BASE_URL", "NETGSM_USERCODE", "NETGSM_PASSWORD", "NETGSM_HEADER"));

    @Override
    public void initialize(ConfigurableApplicationContext context) {
        ConfigurableEnvironment environment = context.getEnvironment();
        String[] required = Arrays.stream(environment.getActiveProfiles())
                .flatMap(profile -> REQUIRED_BY_PROFILE.getOrDefault(profile, List.of()).stream())
                .distinct()
                .toArray(String[]::new);
        environment.setRequiredProperties(required);
        environment.validateRequiredProperties();
    }
}
