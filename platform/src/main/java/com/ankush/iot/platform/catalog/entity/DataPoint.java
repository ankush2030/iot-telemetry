package com.ankush.iot.platform.catalog.entity;

import com.ankush.iot.platform.common.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "data_point")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED) // JPA needs it; protected so we don't use it
public class DataPoint extends BaseEntity {

    @Column(name = "key", nullable = false, updatable = false, length = 50)
    private String key;                          // immutable: no setter

    @Setter
    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Setter
    @Column(name = "description", columnDefinition = "text")
    private String description;

    @Setter
    @Enumerated(EnumType.STRING)                 // store "NUMBER", not 0
    @Column(name = "data_type", nullable = false, length = 20)
    private DataType dataType;

    public DataPoint(String key, String name, String description, DataType dataType) {
        this.key = key;
        this.name = name;
        this.description = description;
        this.dataType = dataType;
    }
}