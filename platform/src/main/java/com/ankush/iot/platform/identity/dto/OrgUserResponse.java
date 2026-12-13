package com.ankush.iot.platform.identity.dto;

import com.ankush.iot.platform.identity.entity.AppUser;
import com.ankush.iot.platform.identity.entity.Role;
import com.ankush.iot.platform.identity.entity.UserStatus;

import java.time.Instant;

public record OrgUserResponse(
        Long id,
        String email,
        String fullName,
        UserStatus status,
        boolean mustChangePassword,
        Instant lastLoginAt,
        RoleSummary role,
        Instant createdAt,
        Instant updatedAt
) {
    public record RoleSummary(Long id, String name) {
        public static RoleSummary from(Role role) {
            return new RoleSummary(role.getId(), role.getName());
        }
    }

    public static OrgUserResponse from(AppUser user, Role role) {
        return new OrgUserResponse(
                user.getId(),
                user.getEmail(),
                user.getFullName(),
                user.getStatus(),
                user.isMustChangePassword(),
                user.getLastLoginAt(),
                RoleSummary.from(role),
                user.getCreatedAt(),
                user.getUpdatedAt()
        );
    }
}
