package com.satmis.common;

public final class ValidationPatterns {

    // Turkish mobile numbers only: verification codes are sent by SMS through a Turkish provider
    public static final String MOBILE_PHONE = "^(\\+90|90|0)?5[0-9]{9}$";

    private ValidationPatterns() {
    }
}
