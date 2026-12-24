package com.ankush.iot.platform.catalog.service;

import com.ankush.iot.platform.catalog.dto.AssetTemplateCreateRequest;
import com.ankush.iot.platform.catalog.dto.AssetTemplateResponse;
import com.ankush.iot.platform.catalog.dto.AssetTemplateStatusUpdateRequest;
import com.ankush.iot.platform.catalog.dto.AssetTemplateUpdateRequest;
import com.ankush.iot.platform.catalog.dto.AssetTypeDataPointResponse;
import com.ankush.iot.platform.catalog.entity.AssetTemplate;
import com.ankush.iot.platform.catalog.entity.AssetTemplateDataPoint;
import com.ankush.iot.platform.catalog.entity.AssetType;
import com.ankush.iot.platform.catalog.entity.AssetTypeDataPoint;
import com.ankush.iot.platform.catalog.repository.AssetTemplateDataPointRepository;
import com.ankush.iot.platform.catalog.repository.AssetTemplateRepository;
import com.ankush.iot.platform.catalog.repository.AssetTypeDataPointRepository;
import com.ankush.iot.platform.catalog.repository.AssetTypeRepository;
import com.ankush.iot.platform.common.dto.PageResponse;
import com.ankush.iot.platform.common.exception.BadRequestException;
import com.ankush.iot.platform.common.exception.ConflictException;
import com.ankush.iot.platform.common.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AssetTemplateService {

    private final AssetTemplateRepository templateRepository;
    private final AssetTemplateDataPointRepository templateDataPointRepository;
    private final AssetTypeRepository assetTypeRepository;
    private final AssetTypeDataPointRepository mappingRepository;

    public PageResponse<AssetTemplateResponse> list(Long assetTypeId, Pageable pageable) {
        Page<AssetTemplate> page;
        if (assetTypeId != null) {
            if (!assetTypeRepository.existsById(assetTypeId)) {
                throw new ResourceNotFoundException("AssetType", assetTypeId);
            }
            page = templateRepository.findAllByAssetTypeId(assetTypeId, pageable);
        } else {
            page = templateRepository.findAll(pageable);
        }

        if (page.isEmpty()) {
            return PageResponse.from(page.map(t -> AssetTemplateResponse.from(t, List.of())));
        }

        List<Long> templateIds = page.getContent().stream().map(AssetTemplate::getId).toList();
        Map<Long, List<AssetTypeDataPointResponse>> dataPointsByTemplateId = new HashMap<>();
        for (AssetTemplateDataPoint selection :
                templateDataPointRepository.findAllByAssetTemplateIdInWithDataPoint(templateIds)) {
            dataPointsByTemplateId
                    .computeIfAbsent(selection.getAssetTemplate().getId(), ignored -> new ArrayList<>())
                    .add(AssetTypeDataPointResponse.from(selection.getAssetTypeDataPoint()));
        }

        return PageResponse.from(page.map(t ->
                AssetTemplateResponse.from(t, dataPointsByTemplateId.getOrDefault(t.getId(), List.of()))));
    }

    public AssetTemplateResponse get(Long id) {
        return toResponse(findOrThrow(id));
    }

    @Transactional
    public AssetTemplateResponse create(AssetTemplateCreateRequest req) {
        AssetType assetType = assetTypeRepository.findById(req.assetTypeId())
                .orElseThrow(() -> new ResourceNotFoundException("AssetType", req.assetTypeId()));

        if (templateRepository.existsByAssetTypeIdAndKey(req.assetTypeId(), req.key())) {
            throw new ConflictException(
                    "Asset template with key '" + req.key() + "' already exists for asset type '" + assetType.getKey() + "'");
        }

        List<AssetTypeDataPoint> mappings = loadAndValidateMappings(req.assetTypeId(), req.assetTypeDataPointIds());

        AssetTemplate template = templateRepository.save(
                new AssetTemplate(assetType, req.key(), req.name(), req.description()));

        List<AssetTemplateDataPoint> selections = mappings.stream()
                .map(mapping -> new AssetTemplateDataPoint(template, mapping))
                .toList();
        templateDataPointRepository.saveAllAndFlush(selections);

        return toResponse(template);
    }

    @Transactional
    public AssetTemplateResponse update(Long id, AssetTemplateUpdateRequest req) {
        AssetTemplate template = findOrThrow(id);
        Long assetTypeId = template.getAssetType().getId();

        // Validate the new set before mutating or replacing existing selections
        List<AssetTypeDataPoint> mappings = loadAndValidateMappings(assetTypeId, req.assetTypeDataPointIds());

        template.setName(req.name());
        template.setDescription(req.description());
        templateRepository.saveAndFlush(template);

        // Replace-all rather than diff, matching RoleService.replacePermissions
        templateDataPointRepository.deleteAllByAssetTemplateId(id);
        List<AssetTemplateDataPoint> selections = mappings.stream()
                .map(mapping -> new AssetTemplateDataPoint(template, mapping))
                .toList();
        templateDataPointRepository.saveAllAndFlush(selections);

        return toResponse(template);
    }

    @Transactional
    public AssetTemplateResponse updateStatus(Long id, AssetTemplateStatusUpdateRequest req) {
        AssetTemplate template = findOrThrow(id);
        // Once Assets/devices exist, consider blocking ACTIVE->ARCHIVED or ARCHIVED->ACTIVE
        // transitions based on whether devices reference this template — not needed yet.
        template.setStatus(req.status());
        templateRepository.saveAndFlush(template);
        return toResponse(template);
    }

    @Transactional
    public void delete(Long id) {
        AssetTemplate template = findOrThrow(id);
        // Once Assets/devices exist, block deletion with 409 if any device references this template —
        // not needed yet since that entity doesn't exist.
        templateDataPointRepository.deleteAllByAssetTemplateId(id);
        templateRepository.delete(template);
    }

    // ---------- helpers ----------

    private AssetTemplate findOrThrow(Long id) {
        return templateRepository.findWithAssetTypeById(id)
                .orElseThrow(() -> new ResourceNotFoundException("AssetTemplate", id));
    }

    private AssetTemplateResponse toResponse(AssetTemplate template) {
        List<AssetTypeDataPointResponse> dataPoints = templateDataPointRepository
                .findAllByAssetTemplateIdWithDataPoint(template.getId()).stream()
                .map(selection -> AssetTypeDataPointResponse.from(selection.getAssetTypeDataPoint()))
                .toList();
        return AssetTemplateResponse.from(template, dataPoints);
    }

    private List<AssetTypeDataPoint> loadAndValidateMappings(Long assetTypeId, Set<Long> mappingIds) {
        Map<Long, AssetTypeDataPoint> found = mappingRepository.findAllById(mappingIds).stream()
                .collect(Collectors.toMap(AssetTypeDataPoint::getId, Function.identity()));

        List<AssetTypeDataPoint> validated = new ArrayList<>(mappingIds.size());
        for (Long mappingId : mappingIds) {
            AssetTypeDataPoint mapping = found.get(mappingId);
            if (mapping == null) {
                throw new ResourceNotFoundException("AssetTypeDataPoint", mappingId);
            }
            if (!mapping.getAssetType().getId().equals(assetTypeId)) {
                throw new BadRequestException(
                        "AssetTypeDataPoint " + mappingId + " belongs to a different asset type");
            }
            validated.add(mapping);
        }
        return validated;
    }
}
