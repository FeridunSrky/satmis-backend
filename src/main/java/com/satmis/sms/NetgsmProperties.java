package com.satmis.sms;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.net.URI;
import java.time.Duration;

@Validated
@ConfigurationProperties(prefix = "app.sms.netgsm")
public record NetgsmProperties(
        @NotNull URI baseUrl,
        // Subscriber number used as the API user
        @NotBlank String usercode,
        @NotBlank String password,
        // Sender name approved on the Netgsm account
        @NotBlank String header,
        @NotNull Duration connectTimeout,
        @NotNull Duration readTimeout
) {
}
