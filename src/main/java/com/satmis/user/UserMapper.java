package com.satmis.user;

import com.satmis.auth.dto.RegisterRequest;
import com.satmis.user.dto.UpdateProfileRequest;
import com.satmis.user.dto.AdminUserResponse;
import com.satmis.user.dto.UserResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface UserMapper {

    UserResponse toResponse(User user, boolean phoneVerificationEnabled);

    AdminUserResponse toAdminResponse(User user, long listingCount);

    // Email and phone are normalized and password hashed in the service; role is never taken from the client
    @Mapping(target = "email", ignore = true)
    @Mapping(target = "password", ignore = true)
    @Mapping(target = "role", ignore = true)
    @Mapping(target = "enabled", ignore = true)
    @Mapping(target = "emailVerified", ignore = true)
    @Mapping(target = "phone", ignore = true)
    @Mapping(target = "phoneVerified", ignore = true)
    User toEntity(RegisterRequest request);

    // The phone is normalized in the service, which also drops its verification when it changes
    @Mapping(target = "email", ignore = true)
    @Mapping(target = "password", ignore = true)
    @Mapping(target = "role", ignore = true)
    @Mapping(target = "enabled", ignore = true)
    @Mapping(target = "emailVerified", ignore = true)
    @Mapping(target = "phone", ignore = true)
    @Mapping(target = "phoneVerified", ignore = true)
    void updateProfile(UpdateProfileRequest request, @MappingTarget User user);
}
