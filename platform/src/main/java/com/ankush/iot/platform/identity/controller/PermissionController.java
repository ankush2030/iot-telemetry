package com.ankush.iot.platform.identity.controller;

import com.ankush.iot.platform.identity.dto.PermissionResponse;
import com.ankush.iot.platform.identity.service.PermissionService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/permissions")
@RequiredArgsConstructor
@Tag(name = "Permissions")
public class PermissionController {

    private final PermissionService permissionService;

    @GetMapping
    @PreAuthorize("hasAuthority('ROLES_READ')")
    public List<PermissionResponse> list() {
        return permissionService.listAvailableForCurrentOrg();
    }
}
