package com.ankush.iot.platform.catalog.repository;

import com.ankush.iot.platform.catalog.entity.AssetTemplate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AssetTemplateRepository extends JpaRepository<AssetTemplate, Long> {

    boolean existsByAssetTypeIdAndKey(Long assetTypeId, String key);

    @EntityGraph(attributePaths = "assetType")
    Page<AssetTemplate> findAllByAssetTypeId(Long assetTypeId, Pageable pageable);

    @Override
    @EntityGraph(attributePaths = "assetType")
    Page<AssetTemplate> findAll(Pageable pageable);

    @EntityGraph(attributePaths = "assetType")
    Optional<AssetTemplate> findWithAssetTypeById(Long id);
}
