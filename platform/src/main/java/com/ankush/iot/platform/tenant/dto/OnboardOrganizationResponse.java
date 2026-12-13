package com.ankush.iot.platform.tenant.dto;

import com.ankush.iot.platform.identity.entity.AppUser;

public record OnboardOrganizationResponse(
        OrganizationResponse organization,
        AdminSummary admin
) {
    public record AdminSummary(
            Long id,
            String email,
            String fullName,
            boolean mustChangePassword
    ) {
        public static AdminSummary from(AppUser user) {
            return new AdminSummary(
                    user.getId(),
                    user.getEmail(),
                    user.getFullName(),
                    user.isMustChangePassword()
            );
        }
    }

    public static OnboardOrganizationResponse from(OrganizationResponse organization, AppUser admin) {
        return new OnboardOrganizationResponse(organization, AdminSummary.from(admin));
    }
}
