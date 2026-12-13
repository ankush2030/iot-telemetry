package com.ankush.iot.platform.identity.service;

import com.ankush.iot.platform.common.exception.ResourceNotFoundException;
import com.ankush.iot.platform.common.security.Feature;
import com.ankush.iot.platform.identity.entity.AppUser;
import com.ankush.iot.platform.identity.entity.Permission;
import com.ankush.iot.platform.identity.entity.Role;
import com.ankush.iot.platform.identity.entity.UserType;
import com.ankush.iot.platform.identity.repository.RoleRepository;
import com.ankush.iot.platform.tenant.entity.Organization;
import com.ankush.iot.platform.tenant.repository.OrganizationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuthorityService {

    private final RoleRepository roleRepository;
    private final OrganizationRepository organizationRepository;

    public List<String> authoritiesFor(AppUser user) {
        if (user.getUserType() == UserType.PLATFORM) {
            return List.of("PLATFORM_ADMIN");
        }
        if (user.getOrgId() == null || user.getRoleId() == null) {
            return List.of();
        }

        Organization org = organizationRepository.findById(user.getOrgId())
                .orElseThrow(() -> new ResourceNotFoundException("Organization", user.getOrgId()));
        Role role = roleRepository.findByIdAndOrgId(user.getRoleId(), user.getOrgId())
                .orElseThrow(() -> new ResourceNotFoundException("Role", user.getRoleId()));

        Set<Feature> entitlements = org.getEntitlements();
        return role.getPermissions().stream()
                .filter(permission -> permission.isAllowedFor(entitlements))
                .sorted(Comparator.comparingInt(Permission::ordinal))
                .map(Permission::name)
                .toList();
    }
}
