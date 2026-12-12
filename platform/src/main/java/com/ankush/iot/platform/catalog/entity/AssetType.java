package com.ankush.iot.platform.catalog.entity;

import com.ankush.iot.platform.common.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "asset_type")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AssetType extends BaseEntity {

    @Column(name = "key", nullable = false, updatable = false, length = 50)
    private String key;

    @Setter
    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Setter
    @Column(name = "description", columnDefinition = "text")
    private String description;

    public AssetType(String key, String name, String description) {
        this.key = key;
        this.name = name;
        this.description = description;
    }
}