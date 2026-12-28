package com.ankush.iot.platform.catalog.dto;

import com.ankush.iot.platform.catalog.entity.AssetTemplate;
import com.ankush.iot.platform.catalog.entity.AssetTemplateStatus;

import java.time.Instant;
import java.util.List;

public record AssetTemplateResponse(
        Long id,
        Long assetTypeId,
        String assetTypeKey,
        String key,
        String name,
        String description,
        AssetTemplateStatus status,
        List<AssetTypeDataPointResponse> dataPoints,
        Instant createdAt,
        Instant updatedAt
) {
    // Must be called inside a transaction (touches the lazy assetType)
    public static AssetTemplateResponse from(AssetTemplate template, List<AssetTypeDataPointResponse> dataPoints) {
        return new AssetTemplateResponse(
                template.getId(),
                template.getAssetType().getId(),
                template.getAssetType().getKey(),
                template.getKey(),
                template.getName(),
                template.getDescription(),
                template.getStatus(),
                dataPoints,
                template.getCreatedAt(),
                template.getUpdatedAt()
        );
    }
}
