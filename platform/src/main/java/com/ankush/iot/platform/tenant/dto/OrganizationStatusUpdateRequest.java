package com.ankush.iot.platform.tenant.dto;

import com.ankush.iot.platform.tenant.entity.OrgStatus;
import jakarta.validation.constraints.NotNull;

public record OrganizationStatusUpdateRequest(
        @NotNull OrgStatus status
) {
}
