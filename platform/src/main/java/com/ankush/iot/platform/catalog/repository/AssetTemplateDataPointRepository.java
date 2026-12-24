package com.ankush.iot.platform.catalog.repository;

import com.ankush.iot.platform.catalog.entity.AssetTemplateDataPoint;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface AssetTemplateDataPointRepository extends JpaRepository<AssetTemplateDataPoint, Long> {

    boolean existsByAssetTypeDataPointId(Long assetTypeDataPointId);

    @Modifying(flushAutomatically = true)
    @Query("delete from AssetTemplateDataPoint m where m.assetTemplate.id = :assetTemplateId")
    void deleteAllByAssetTemplateId(@Param("assetTemplateId") Long assetTemplateId);

    // join fetch = load selection + mapping + data point in ONE query (avoids N+1 queries)
    @Query("""
           select m from AssetTemplateDataPoint m
           join fetch m.assetTypeDataPoint atdp
           join fetch atdp.dataPoint d
           where m.assetTemplate.id = :assetTemplateId
           order by d.key
           """)
    List<AssetTemplateDataPoint> findAllByAssetTemplateIdWithDataPoint(
            @Param("assetTemplateId") Long assetTemplateId);

    @Query("""
           select m from AssetTemplateDataPoint m
           join fetch m.assetTypeDataPoint atdp
           join fetch atdp.dataPoint d
           where m.assetTemplate.id in :assetTemplateIds
           order by d.key
           """)
    List<AssetTemplateDataPoint> findAllByAssetTemplateIdInWithDataPoint(
            @Param("assetTemplateIds") Collection<Long> assetTemplateIds);
}
