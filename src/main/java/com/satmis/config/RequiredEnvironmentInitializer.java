package com.satmis.config;

import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.Profiles;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

// Spring keeps an unresolved ${VAR} as literal text, so a missing variable would only surface later
// as a misleading error (e.g. "password authentication failed"). Failing here names the variable.
public class RequiredEnvironmentInitializer implements ApplicationContextInitializer<ConfigurableApplicationContext> {

    private static final Map<String, List<String>> REQUIRED_BY_PROFILE = Map.of(
            "dev", List.of("JWT_SECRET", "DB_PASSWORD", "STORAGE_ACCESS_KEY", "STORAGE_SECRET_KEY"),
            "prod", List.of("JWT_SECRET", "DB_URL", "DB_USERNAME", "DB_PASSWORD", "CORS_ALLOWED_ORIGINS",
                    "MAIL_HOST", "MAIL_USERNAME", "MAIL_PASSWORD", "MAIL_FROM", "FRONTEND_BASE_URL",
                    "STORAGE_ENDPOINT", "STORAGE_BUCKET", "STORAGE_ACCESS_KEY", "STORAGE_SECRET_KEY",
                    "STORAGE_PUBLIC_BASE_URL"));
    private static final List<String> SMS_VARIABLES = List.of("NETGSM_USERCODE", "NETGSM_PASSWORD", "NETGSM_HEADER");

    @Override
    public void initialize(ConfigurableApplicationContext context) {
        ConfigurableEnvironment environment = context.getEnvironment();
        Stream<String> byProfile = Arrays.stream(environment.getActiveProfiles())
                .flatMap(profile -> REQUIRED_BY_PROFILE.getOrDefault(profile, List.of()).stream());
        String[] required = Stream.concat(byProfile, smsVariables(environment).stream())
                .distinct()
                .toArray(String[]::new);
        environment.setRequiredProperties(required);
        environment.validateRequiredProperties();
    }

    // Production sends real SMS only while phone verification is on
    private static List<String> smsVariables(ConfigurableEnvironment environment) {
        boolean needed = environment.acceptsProfiles(Profiles.of("prod"))
                && environment.getProperty("app.phone-verification.enabled", Boolean.class, true);
        return needed ? SMS_VARIABLES : List.of();
    }
}
