package com.ankush.iot.platform.tenant.controller;

import com.ankush.iot.platform.common.dto.PageResponse;
import com.ankush.iot.platform.tenant.dto.OnboardOrganizationRequest;
import com.ankush.iot.platform.tenant.dto.OnboardOrganizationResponse;
import com.ankush.iot.platform.tenant.dto.OrganizationResponse;
import com.ankush.iot.platform.tenant.dto.OrganizationStatusUpdateRequest;
import com.ankush.iot.platform.tenant.dto.OrganizationUpdateRequest;
import com.ankush.iot.platform.tenant.service.OrganizationService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

@RestController
@RequestMapping("/api/v1/platform/organizations")
@RequiredArgsConstructor
@Tag(name = "Platform - Organizations")
public class OrganizationController {

    private final OrganizationService organizationService;

    @PostMapping
    public ResponseEntity<OnboardOrganizationResponse> onboard(
            @Valid @RequestBody OnboardOrganizationRequest req) {
        OnboardOrganizationResponse created = organizationService.onboard(req);
        return ResponseEntity
                .created(URI.create("/api/v1/platform/organizations/" + created.organization().id()))
                .body(created);
    }

    @GetMapping
    public PageResponse<OrganizationResponse> list(
            @PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return organizationService.list(pageable);
    }

    @GetMapping("/{id}")
    public OrganizationResponse get(@PathVariable Long id) {
        return organizationService.get(id);
    }

    @PutMapping("/{id}")
    public OrganizationResponse update(
            @PathVariable Long id,
            @Valid @RequestBody OrganizationUpdateRequest req) {
        return organizationService.update(id, req);
    }

    @PatchMapping("/{id}/status")
    public OrganizationResponse updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody OrganizationStatusUpdateRequest req) {
        return organizationService.updateStatus(id, req);
    }
}
