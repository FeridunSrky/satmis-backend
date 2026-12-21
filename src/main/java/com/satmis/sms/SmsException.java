package com.satmis.sms;

// Provider failures in one type, so callers never depend on HTTP client or provider details
public class SmsException extends RuntimeException {

    public SmsException(String message) {
        super(message);
    }

    public SmsException(String message, Throwable cause) {
        super(message, cause);
    }
}
