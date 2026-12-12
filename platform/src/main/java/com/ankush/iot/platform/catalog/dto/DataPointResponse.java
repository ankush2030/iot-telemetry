package com.ankush.iot.platform.catalog.dto;

import com.ankush.iot.platform.catalog.entity.DataPoint;
import com.ankush.iot.platform.catalog.entity.DataType;

import java.time.Instant;

public record DataPointResponse(
        Long id,
        String key,
        String name,
        String description,
        DataType dataType,
        Instant createdAt,
        Instant updatedAt
) {
    public static DataPointResponse from(DataPoint e) {
        return new DataPointResponse(e.getId(), e.getKey(), e.getName(), e.getDescription(),
                e.getDataType(), e.getCreatedAt(), e.getUpdatedAt());
    }
}