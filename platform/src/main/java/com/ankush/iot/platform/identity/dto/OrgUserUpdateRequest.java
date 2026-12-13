package com.ankush.iot.platform.identity.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record OrgUserUpdateRequest(
        @NotBlank @Size(max = 100) String fullName,
        @NotNull Long roleId
) {
}
