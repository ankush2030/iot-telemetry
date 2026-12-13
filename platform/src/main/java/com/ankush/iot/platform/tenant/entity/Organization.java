package com.ankush.iot.platform.tenant.entity;

import com.ankush.iot.platform.common.persistence.BaseEntity;
import com.ankush.iot.platform.common.security.Feature;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.BatchSize;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;

@Entity
@Table(name = "organization")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Organization extends BaseEntity {

    @Column(name = "key", nullable = false, updatable = false, unique = true, length = 50)
    private String key;

    @Setter
    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Setter
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private OrgStatus status = OrgStatus.ACTIVE;

    @Setter
    @Column(name = "device_limit", nullable = false)
    private int deviceLimit;

    @Setter
    @Column(name = "alert_rule_limit", nullable = false)
    private int alertRuleLimit;

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "org_entitlement", joinColumns = @JoinColumn(name = "org_id"))
    @Column(name = "feature", nullable = false, length = 30)
    @Enumerated(EnumType.STRING)
    @BatchSize(size = 50)
    private Set<Feature> entitlements = new LinkedHashSet<>();

    public Organization(
            String key,
            String name,
            OrgStatus status,
            int deviceLimit,
            int alertRuleLimit,
            Collection<Feature> entitlements) {
        this.key = key;
        this.name = name;
        this.status = status;
        this.deviceLimit = deviceLimit;
        this.alertRuleLimit = alertRuleLimit;
        replaceEntitlements(entitlements);
    }

    public void replaceEntitlements(Collection<Feature> features) {
        this.entitlements.clear();
        if (features != null) {
            this.entitlements.addAll(features);
        }
    }
}
