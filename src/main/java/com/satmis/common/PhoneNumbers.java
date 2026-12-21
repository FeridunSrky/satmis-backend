package com.satmis.common;

import java.util.regex.Pattern;

public final class PhoneNumbers {

    private static final Pattern NORMALIZED_MOBILE = Pattern.compile("^\\+905[0-9]{9}$");
    private static final int SUBSCRIBER_DIGITS = 10;

    private PhoneNumbers() {
    }

    // 05321234567, 5321234567, 905321234567 and +905321234567 are the same number; one form keeps lookups exact.
    // Expects input that already passed ValidationPatterns.MOBILE_PHONE.
    public static String normalize(String phone) {
        String digits = phone.replaceAll("[^0-9]", "");
        return "+90" + digits.substring(digits.length() - SUBSCRIBER_DIGITS);
    }

    // Numbers saved before only Turkish mobiles were accepted can be anything
    public static boolean isNormalizedMobile(String phone) {
        return phone != null && NORMALIZED_MOBILE.matcher(phone).matches();
    }
}
