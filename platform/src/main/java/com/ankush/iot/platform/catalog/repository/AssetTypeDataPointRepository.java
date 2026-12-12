package com.ankush.iot.platform.catalog.repository;

import com.ankush.iot.platform.catalog.entity.AssetTypeDataPoint;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface AssetTypeDataPointRepository extends JpaRepository<AssetTypeDataPoint, Long> {

    boolean existsByDataPointId(Long dataPointId);           // used by DataPointService.delete/update

    boolean existsByAssetTypeId(Long assetTypeId);           // used by AssetTypeService.delete

    boolean existsByAssetTypeIdAndDataPointId(Long assetTypeId, Long dataPointId);

    @Query("""
           select m from AssetTypeDataPoint m
           join fetch m.dataPoint
           where m.assetType.id = :assetTypeId and m.dataPoint.id = :dataPointId
           """)
    Optional<AssetTypeDataPoint> findOne(@Param("assetTypeId") Long assetTypeId,
                                         @Param("dataPointId") Long dataPointId);

    // join fetch = load mapping + its data point in ONE query (avoids N+1 queries)
    @Query("""
           select m from AssetTypeDataPoint m
           join fetch m.dataPoint d
           where m.assetType.id = :assetTypeId
           order by d.key
           """)
    List<AssetTypeDataPoint> findAllByAssetTypeIdWithDataPoint(@Param("assetTypeId") Long assetTypeId);
}