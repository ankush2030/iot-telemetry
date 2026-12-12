package com.ankush.iot.platform.identity.dto;

import com.ankush.iot.platform.identity.entity.AppUser;
import com.ankush.iot.platform.identity.entity.UserStatus;
import com.ankush.iot.platform.identity.entity.UserType;

import java.time.Instant;
import java.util.List;

public record CurrentUserResponse(
        Long id,
        String email,
        String fullName,
        UserType userType,
        Long orgId,
        UserStatus status,
        boolean mustChangePassword,
        Instant lastLoginAt,
        List<String> authorities
) {
    public static CurrentUserResponse from(AppUser user, List<String> authorities) {
        return new CurrentUserResponse(
                user.getId(),
                user.getEmail(),
                user.getFullName(),
                user.getUserType(),
                user.getOrgId(),
                user.getStatus(),
                user.isMustChangePassword(),
                user.getLastLoginAt(),
                authorities
        );
    }
}
