package com.ankush.iot.platform.identity.entity;

import com.ankush.iot.platform.common.persistence.BaseEntity;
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
@Table(name = "role")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Role extends BaseEntity {

    @Column(name = "org_id", nullable = false, updatable = false)
    private Long orgId;

    @Setter
    @Column(name = "name", nullable = false, length = 50)
    private String name;

    @Setter
    @Column(name = "description", length = 255)
    private String description;

    @Column(name = "is_system", nullable = false, updatable = false)
    private boolean system;

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "role_permission", joinColumns = @JoinColumn(name = "role_id"))
    @Column(name = "permission_code", nullable = false, length = 50)
    @Enumerated(EnumType.STRING)
    @BatchSize(size = 50)
    private Set<Permission> permissions = new LinkedHashSet<>();

    public Role(
            Long orgId,
            String name,
            String description,
            boolean system,
            Collection<Permission> permissions) {
        this.orgId = orgId;
        this.name = name;
        this.description = description;
        this.system = system;
        replacePermissions(permissions);
    }

    public void replacePermissions(Collection<Permission> permissions) {
        this.permissions.clear();
        if (permissions != null) {
            this.permissions.addAll(permissions);
        }
    }
}
