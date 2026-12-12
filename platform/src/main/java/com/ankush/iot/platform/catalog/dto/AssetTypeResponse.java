package com.ankush.iot.platform.catalog.dto;

import com.ankush.iot.platform.catalog.entity.AssetType;

import java.time.Instant;

public record AssetTypeResponse(
        Long id,
        String key,
        String name,
        String description,
        Instant createdAt,
        Instant updatedAt
) {
    public static AssetTypeResponse from(AssetType e) {
        return new AssetTypeResponse(e.getId(), e.getKey(), e.getName(), e.getDescription(),
                e.getCreatedAt(), e.getUpdatedAt());
    }
}