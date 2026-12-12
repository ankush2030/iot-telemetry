package com.ankush.iot.platform.catalog.service;

import com.ankush.iot.platform.catalog.dto.AssetTypeCreateRequest;
import com.ankush.iot.platform.catalog.dto.AssetTypeResponse;
import com.ankush.iot.platform.catalog.dto.AssetTypeUpdateRequest;
import com.ankush.iot.platform.catalog.entity.AssetType;
import com.ankush.iot.platform.catalog.repository.AssetTypeDataPointRepository;
import com.ankush.iot.platform.catalog.repository.AssetTypeRepository;
import com.ankush.iot.platform.common.dto.PageResponse;
import com.ankush.iot.platform.common.exception.ConflictException;
import com.ankush.iot.platform.common.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AssetTypeService {

    private final AssetTypeRepository assetTypeRepository;
    private final AssetTypeDataPointRepository mappingRepository;

    @Transactional
    public AssetTypeResponse create(AssetTypeCreateRequest req) {
        if (assetTypeRepository.existsByKey(req.key())) {
            throw new ConflictException("Asset type with key '" + req.key() + "' already exists");
        }
        AssetType at = new AssetType(req.key(), req.name(), req.description());
        return AssetTypeResponse.from(assetTypeRepository.save(at));
    }

    public PageResponse<AssetTypeResponse> list(Pageable pageable) {
        return PageResponse.from(assetTypeRepository.findAll(pageable).map(AssetTypeResponse::from));
    }

    public AssetTypeResponse get(Long id) {
        return AssetTypeResponse.from(findOrThrow(id));
    }

    @Transactional
    public AssetTypeResponse update(Long id, AssetTypeUpdateRequest req) {
        AssetType at = findOrThrow(id);
        at.setName(req.name());
        at.setDescription(req.description());
        return AssetTypeResponse.from(assetTypeRepository.saveAndFlush(at));
    }

    @Transactional
    public void delete(Long id) {
        AssetType at = findOrThrow(id);
        if (mappingRepository.existsByAssetTypeId(id)) {
            throw new ConflictException("Cannot delete: asset type still has data points. Remove them first");
        }
        assetTypeRepository.delete(at);
    }

    private AssetType findOrThrow(Long id) {
        return assetTypeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("AssetType", id));
    }
}