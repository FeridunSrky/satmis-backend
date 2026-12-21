package com.satmis.common;

// Machine-readable reason for errors the client must handle specifically, where the status code alone is ambiguous
public enum ErrorCode {
    PHONE_REQUIRED,
    EMAIL_NOT_VERIFIED,
    PHONE_NOT_VERIFIED,
    PHONE_CODE_INVALID,
    PHONE_CODE_EXPIRED,
    REFRESH_TOKEN_ROTATED,
    IMAGE_LIMIT_REACHED,
    IMAGE_NOT_UPLOADED,
    IMAGE_INVALID,
    IMAGE_NOT_AVAILABLE,
    SALE_PRICE_OUT_OF_RANGE,
    COMMENT_LIMIT_REACHED,
    REPLY_LIMIT_REACHED,
    ATTACHMENT_LIMIT_REACHED,
    ATTACHMENT_NOT_UPLOADED,
    ATTACHMENT_INVALID,
    ATTACHMENT_NOT_AVAILABLE
}
