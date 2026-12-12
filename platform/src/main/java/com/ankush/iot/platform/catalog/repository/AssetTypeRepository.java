package com.ankush.iot.platform.catalog.repository;

import com.ankush.iot.platform.catalog.entity.AssetType;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AssetTypeRepository extends JpaRepository<AssetType, Long> {

    boolean existsByKey(String key);
}