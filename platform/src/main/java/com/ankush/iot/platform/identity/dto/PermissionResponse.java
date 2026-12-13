package com.ankush.iot.platform.identity.dto;

import com.ankush.iot.platform.common.security.Feature;
import com.ankush.iot.platform.identity.entity.Permission;

public record PermissionResponse(
        String code,
        Feature feature,
        String description
) {
    public static PermissionResponse from(Permission permission) {
        return new PermissionResponse(
                permission.name(),
                permission.getFeature(),
                permission.getDescription()
        );
    }
}
