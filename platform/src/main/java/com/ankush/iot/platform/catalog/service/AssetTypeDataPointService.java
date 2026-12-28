package com.ankush.iot.platform.catalog.service;

import com.ankush.iot.platform.catalog.dto.AssetTypeDataPointCreateRequest;
import com.ankush.iot.platform.catalog.dto.AssetTypeDataPointResponse;
import com.ankush.iot.platform.catalog.dto.AssetTypeDataPointUpdateRequest;
import com.ankush.iot.platform.catalog.entity.AssetType;
import com.ankush.iot.platform.catalog.entity.AssetTypeDataPoint;
import com.ankush.iot.platform.catalog.entity.DataPoint;
import com.ankush.iot.platform.catalog.entity.DataType;
import com.ankush.iot.platform.catalog.repository.AssetTemplateDataPointRepository;
import com.ankush.iot.platform.catalog.repository.AssetTypeDataPointRepository;
import com.ankush.iot.platform.catalog.repository.AssetTypeRepository;
import com.ankush.iot.platform.catalog.repository.DataPointRepository;
import com.ankush.iot.platform.common.exception.BadRequestException;
import com.ankush.iot.platform.common.exception.ConflictException;
import com.ankush.iot.platform.common.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AssetTypeDataPointService {

    private final AssetTypeRepository assetTypeRepository;
    private final DataPointRepository dataPointRepository;
    private final AssetTypeDataPointRepository mappingRepository;
    private final AssetTemplateDataPointRepository templateDataPointRepository;

    public List<AssetTypeDataPointResponse> list(Long assetTypeId) {
        if (!assetTypeRepository.existsById(assetTypeId)) {
            throw new ResourceNotFoundException("AssetType", assetTypeId);
        }
        return mappingRepository.findAllByAssetTypeIdWithDataPoint(assetTypeId).stream()
                .map(AssetTypeDataPointResponse::from)
                .toList();
    }

    @Transactional
    public AssetTypeDataPointResponse add(Long assetTypeId, AssetTypeDataPointCreateRequest req) {
        AssetType assetType = assetTypeRepository.findById(assetTypeId)
                .orElseThrow(() -> new ResourceNotFoundException("AssetType", assetTypeId));
        DataPoint dataPoint = dataPointRepository.findById(req.dataPointId())
                .orElseThrow(() -> new ResourceNotFoundException("DataPoint", req.dataPointId()));

        if (mappingRepository.existsByAssetTypeIdAndDataPointId(assetTypeId, dataPoint.getId())) {
            throw new ConflictException("Data point '" + dataPoint.getKey() + "' is already added to this asset type");
        }

        String unit = blankToNull(req.unit());
        validateAttributes(dataPoint.getDataType(), unit, req.minValue(), req.maxValue(), req.allowedValues());

        AssetTypeDataPoint m = new AssetTypeDataPoint(assetType, dataPoint);
        m.setUnit(unit);
        m.setMinValue(req.minValue());
        m.setMaxValue(req.maxValue());
        m.setAllowedValues(req.allowedValues());
        return AssetTypeDataPointResponse.from(mappingRepository.save(m));
    }

    @Transactional
    public AssetTypeDataPointResponse update(Long assetTypeId, Long dataPointId, AssetTypeDataPointUpdateRequest req) {
        AssetTypeDataPoint m = findOrThrow(assetTypeId, dataPointId);

        String unit = blankToNull(req.unit());
        validateAttributes(m.getDataPoint().getDataType(), unit, req.minValue(), req.maxValue(), req.allowedValues());

        m.setUnit(unit);
        m.setMinValue(req.minValue());
        m.setMaxValue(req.maxValue());
        m.setAllowedValues(req.allowedValues());
        return AssetTypeDataPointResponse.from(mappingRepository.saveAndFlush(m));
    }

    @Transactional
    public void remove(Long assetTypeId, Long dataPointId) {
        AssetTypeDataPoint mapping = findOrThrow(assetTypeId, dataPointId);
        if (templateDataPointRepository.existsByAssetTypeDataPointId(mapping.getId())) {
            throw new ConflictException(
                    "Cannot remove: this data point mapping is used by one or more asset templates");
        }
        mappingRepository.delete(mapping);
    }

    // ---------- helpers ----------

    private AssetTypeDataPoint findOrThrow(Long assetTypeId, Long dataPointId) {
        return mappingRepository.findOne(assetTypeId, dataPointId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "AssetTypeDataPoint", assetTypeId + "/" + dataPointId));
    }

    /** Rules from catalog.md: which attributes are allowed for which data type. */
    private void validateAttributes(DataType type, String unit, BigDecimal min, BigDecimal max,
                                    List<String> allowedValues) {
        boolean hasRangeOrUnit = unit != null || min != null || max != null;

        switch (type) {
            case NUMBER -> {
                if (allowedValues != null) {
                    throw new BadRequestException("allowedValues is only allowed for ENUM data points");
                }
                if (min != null && max != null && min.compareTo(max) > 0) {
                    throw new BadRequestException("minValue must be less than or equal to maxValue");
                }
            }
            case ENUM -> {
                if (hasRangeOrUnit) {
                    throw new BadRequestException("unit, minValue and maxValue are only allowed for NUMBER data points");
                }
                if (allowedValues == null || allowedValues.isEmpty()) {
                    throw new BadRequestException("allowedValues is required for ENUM data points");
                }
                if (new HashSet<>(allowedValues).size() != allowedValues.size()) {
                    throw new BadRequestException("allowedValues must not contain duplicates");
                }
            }
            case BOOLEAN, STRING -> {
                if (hasRangeOrUnit || allowedValues != null) {
                    throw new BadRequestException(type + " data points cannot have unit, minValue, maxValue or allowedValues");
                }
            }
        }
    }

    private static String blankToNull(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }
}