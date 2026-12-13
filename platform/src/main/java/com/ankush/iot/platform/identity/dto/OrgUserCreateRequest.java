package com.ankush.iot.platform.identity.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record OrgUserCreateRequest(
        @NotBlank @Email @Size(max = 255) String email,
        @NotBlank @Size(max = 100) String fullName,
        @NotNull Long roleId,
        @NotBlank @Size(min = 8, max = 72) String temporaryPassword
) {
}
