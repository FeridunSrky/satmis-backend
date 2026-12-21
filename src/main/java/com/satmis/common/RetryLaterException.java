package com.satmis.common;

import lombok.Getter;
import org.springframework.http.HttpStatus;

// A 429 decided by business rules (not the IP rate limit); the client reads Retry-After to show a countdown
@Getter
public class RetryLaterException extends ApiException {

    private final long retryAfterSeconds;

    public RetryLaterException(long retryAfterSeconds, String message) {
        super(HttpStatus.TOO_MANY_REQUESTS, message);
        this.retryAfterSeconds = retryAfterSeconds;
    }
}
