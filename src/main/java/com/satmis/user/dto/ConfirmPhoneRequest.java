package com.satmis.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record ConfirmPhoneRequest(
        @NotBlank(message = "Doğrulama kodu zorunludur")
        @Pattern(regexp = "^[0-9]{6}$", message = "Doğrulama kodu 6 haneli olmalıdır")
        String code
) {
}
