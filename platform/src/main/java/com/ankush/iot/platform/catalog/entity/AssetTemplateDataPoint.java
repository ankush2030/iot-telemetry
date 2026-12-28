package com.ankush.iot.platform.catalog.entity;

import com.ankush.iot.platform.common.persistence.BaseEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "asset_template_data_point")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AssetTemplateDataPoint extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "asset_template_id", nullable = false, updatable = false)
    private AssetTemplate assetTemplate;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "asset_type_data_point_id", nullable = false, updatable = false)
    private AssetTypeDataPoint assetTypeDataPoint;

    public AssetTemplateDataPoint(AssetTemplate assetTemplate, AssetTypeDataPoint assetTypeDataPoint) {
        this.assetTemplate = assetTemplate;
        this.assetTypeDataPoint = assetTypeDataPoint;
    }
}
