package com.satmis.user.dto;

import com.satmis.enums.Role;

public record UserResponse(
        Long id,
        String email,
        boolean emailVerified,
        String firstName,
        String lastName,
        String phone,
        boolean phoneVerified,
        // Site-wide setting: when false, nobody is asked to verify and clients hide the phone verification UI
        boolean phoneVerificationEnabled,
        Role role
) {
}
