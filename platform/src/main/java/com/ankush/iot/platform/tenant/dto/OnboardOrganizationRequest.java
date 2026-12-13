package com.ankush.iot.platform.tenant.dto;

import com.ankush.iot.platform.common.security.Feature;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.Set;

public record OnboardOrganizationRequest(
        @NotBlank
        @Pattern(
                regexp = "^[a-z][a-z0-9_]{1,49}$",
                message = "must start with a lowercase letter and contain only lowercase letters, digits, underscore (2-50 chars)"
        )
        String key,

        @NotBlank
        @Size(max = 100)
        String name,

        @NotNull
        @Min(0)
        Integer deviceLimit,

        @NotNull
        @Min(0)
        Integer alertRuleLimit,

        @NotNull
        Set<Feature> entitlements,

        @NotNull
        @Valid
        AdminUserRequest admin
) {
    public record AdminUserRequest(
            @NotBlank @Email @Size(max = 255) String email,
            @NotBlank @Size(max = 100) String fullName,
            @NotBlank @Size(min = 8, max = 72) String temporaryPassword
    ) {
    }
}
