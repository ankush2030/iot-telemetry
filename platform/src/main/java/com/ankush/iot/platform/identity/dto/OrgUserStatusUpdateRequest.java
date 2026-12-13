package com.ankush.iot.platform.identity.dto;

import com.ankush.iot.platform.identity.entity.UserStatus;
import jakarta.validation.constraints.NotNull;

public record OrgUserStatusUpdateRequest(
        @NotNull UserStatus status
) {
}
