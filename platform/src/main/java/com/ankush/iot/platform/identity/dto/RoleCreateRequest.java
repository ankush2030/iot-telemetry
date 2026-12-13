package com.ankush.iot.platform.identity.dto;

import com.ankush.iot.platform.identity.entity.Permission;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.Set;

public record RoleCreateRequest(
        @NotBlank @Size(max = 50) String name,
        @Size(max = 255) String description,
        @NotEmpty Set<Permission> permissions
) {
}
