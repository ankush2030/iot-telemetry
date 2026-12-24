package com.ankush.iot.platform.catalog.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.Set;

public record AssetTemplateUpdateRequest(
        @NotBlank @Size(max = 100) String name,
        @Size(max = 1000) String description,
        @NotEmpty Set<@NotNull Long> assetTypeDataPointIds
) {}
