package com.ankush.iot.platform.catalog.dto;

import com.ankush.iot.platform.catalog.entity.AssetTemplateStatus;
import jakarta.validation.constraints.NotNull;

public record AssetTemplateStatusUpdateRequest(
        @NotNull AssetTemplateStatus status
) {}
