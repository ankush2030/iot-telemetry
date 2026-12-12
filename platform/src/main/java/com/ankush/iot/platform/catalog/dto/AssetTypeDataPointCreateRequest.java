package com.ankush.iot.platform.catalog.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

public record AssetTypeDataPointCreateRequest(
        @NotNull Long dataPointId,
        @Size(max = 20) String unit,
        BigDecimal minValue,
        BigDecimal maxValue,
        @Size(max = 50) List<@NotBlank @Size(max = 50) String> allowedValues
) {}