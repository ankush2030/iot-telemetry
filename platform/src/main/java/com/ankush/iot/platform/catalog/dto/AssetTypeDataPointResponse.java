package com.ankush.iot.platform.catalog.dto;

import com.ankush.iot.platform.catalog.entity.AssetTypeDataPoint;
import com.ankush.iot.platform.catalog.entity.DataType;

import java.math.BigDecimal;
import java.util.List;

public record AssetTypeDataPointResponse(
        Long id,
        Long assetTypeId,
        Long dataPointId,
        String dataPointKey,
        String dataPointName,
        DataType dataType,
        String unit,
        BigDecimal minValue,
        BigDecimal maxValue,
        List<String> allowedValues
) {
    // Must be called inside a transaction (touches the lazy dataPoint)
    public static AssetTypeDataPointResponse from(AssetTypeDataPoint m) {
        return new AssetTypeDataPointResponse(
                m.getId(),
                m.getAssetType().getId(),        // id of a lazy proxy: no extra query
                m.getDataPoint().getId(),
                m.getDataPoint().getKey(),
                m.getDataPoint().getName(),
                m.getDataPoint().getDataType(),
                m.getUnit(),
                m.getMinValue(),
                m.getMaxValue(),
                m.getAllowedValues()
        );
    }
}