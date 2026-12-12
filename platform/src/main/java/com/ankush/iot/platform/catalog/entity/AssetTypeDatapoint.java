package com.ankush.iot.platform.catalog.entity;

import com.ankush.iot.platform.common.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.util.List;

@Entity
@Table(name = "asset_type_data_point")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AssetTypeDataPoint extends BaseEntity {

    // LAZY: don't load the full AssetType/DataPoint unless we touch them
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "asset_type_id", nullable = false, updatable = false)
    private AssetType assetType;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "data_point_id", nullable = false, updatable = false)
    private DataPoint dataPoint;

    @Setter
    @Column(name = "unit", length = 20)
    private String unit;

    @Setter
    @Column(name = "min_value")
    private BigDecimal minValue;          // BigDecimal for NUMERIC: no float rounding

    @Setter
    @Column(name = "max_value")
    private BigDecimal maxValue;

    @Setter
    @JdbcTypeCode(SqlTypes.JSON)          // List<String> <-> JSONB ["cool","heat"]
    @Column(name = "allowed_values", columnDefinition = "jsonb")
    private List<String> allowedValues;

    public AssetTypeDataPoint(AssetType assetType, DataPoint dataPoint) {
        this.assetType = assetType;
        this.dataPoint = dataPoint;
    }
}