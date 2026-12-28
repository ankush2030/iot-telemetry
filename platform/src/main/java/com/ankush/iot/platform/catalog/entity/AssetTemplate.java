package com.ankush.iot.platform.catalog.entity;

import com.ankush.iot.platform.common.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "asset_template")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AssetTemplate extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "asset_type_id", nullable = false, updatable = false)
    private AssetType assetType;

    @Column(name = "key", nullable = false, updatable = false, length = 50)
    private String key;

    @Setter
    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Setter
    @Column(name = "description", columnDefinition = "text")
    private String description;

    @Setter
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private AssetTemplateStatus status = AssetTemplateStatus.ACTIVE;

    public AssetTemplate(AssetType assetType, String key, String name, String description) {
        this.assetType = assetType;
        this.key = key;
        this.name = name;
        this.description = description;
        this.status = AssetTemplateStatus.ACTIVE;
    }
}
