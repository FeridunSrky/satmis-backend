package com.satmis.user;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

// Every SMS costs money, so sending is limited per user on top of the per-IP rate limit
@Validated
@ConfigurationProperties(prefix = "app.phone-verification")
public record PhoneVerificationProperties(
        @NotNull Duration codeTtl,
        // Wrong codes allowed before the code stops working
        @Positive int maxFailedAttempts,
        @NotNull Duration resendCooldown,
        @Positive int maxSendsPerWindow,
        @NotNull Duration sendWindow
) {
}
