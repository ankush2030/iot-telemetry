package com.ankush.iot.platform.identity.service;

import com.ankush.iot.platform.common.exception.ResourceNotFoundException;
import com.ankush.iot.platform.common.security.Feature;
import com.ankush.iot.platform.identity.dto.PermissionResponse;
import com.ankush.iot.platform.identity.entity.Permission;
import com.ankush.iot.platform.identity.security.CurrentUser;
import com.ankush.iot.platform.tenant.entity.Organization;
import com.ankush.iot.platform.tenant.repository.OrganizationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PermissionService {

    private final CurrentUser currentUser;
    private final OrganizationRepository organizationRepository;

    public List<PermissionResponse> listAvailableForCurrentOrg() {
        Long orgId = currentUser.requireOrgId();
        Organization org = organizationRepository.findById(orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Organization", orgId));

        Set<Feature> entitlements = org.getEntitlements();
        return Arrays.stream(Permission.values())
                .filter(permission -> permission.isAllowedFor(entitlements))
                .map(PermissionResponse::from)
                .toList();
    }
}
