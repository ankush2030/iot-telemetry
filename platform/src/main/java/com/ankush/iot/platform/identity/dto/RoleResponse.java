package com.ankush.iot.platform.identity.dto;

import com.ankush.iot.platform.identity.entity.Permission;
import com.ankush.iot.platform.identity.entity.Role;

import java.time.Instant;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.stream.Collectors;

public record RoleResponse(
        Long id,
        String name,
        String description,
        boolean system,
        Set<Permission> permissions,
        long userCount,
        Instant createdAt,
        Instant updatedAt
) {
    public static RoleResponse from(Role role, long userCount) {
        Set<Permission> sortedPermissions = role.getPermissions().stream()
                .sorted(Comparator.comparingInt(Permission::ordinal))
                .collect(Collectors.toCollection(LinkedHashSet::new));

        return new RoleResponse(
                role.getId(),
                role.getName(),
                role.getDescription(),
                role.isSystem(),
                sortedPermissions,
                userCount,
                role.getCreatedAt(),
                role.getUpdatedAt()
        );
    }
}
