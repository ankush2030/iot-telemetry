package com.ankush.iot.platform.catalog.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.Set;

public record AssetTemplateCreateRequest(
        @NotNull Long assetTypeId,

        @NotBlank
        @Pattern(regexp = "^[a-z][a-z0-9_]{1,49}$",
                 message = "must start with a lowercase letter and contain only lowercase letters, digits, underscore (2-50 chars)")
        String key,

        @NotBlank @Size(max = 100) String name,

        @Size(max = 1000) String description,

        @NotEmpty Set<@NotNull Long> assetTypeDataPointIds
) {}
