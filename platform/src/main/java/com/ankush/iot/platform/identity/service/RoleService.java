package com.ankush.iot.platform.identity.service;

import com.ankush.iot.platform.common.exception.BadRequestException;
import com.ankush.iot.platform.common.exception.ConflictException;
import com.ankush.iot.platform.common.exception.ResourceNotFoundException;
import com.ankush.iot.platform.common.security.Feature;
import com.ankush.iot.platform.identity.dto.RoleCreateRequest;
import com.ankush.iot.platform.identity.dto.RoleResponse;
import com.ankush.iot.platform.identity.dto.RoleUpdateRequest;
import com.ankush.iot.platform.identity.entity.Permission;
import com.ankush.iot.platform.identity.entity.Role;
import com.ankush.iot.platform.identity.repository.AppUserRepository;
import com.ankush.iot.platform.identity.repository.RoleRepository;
import com.ankush.iot.platform.identity.security.CurrentUser;
import com.ankush.iot.platform.tenant.entity.Organization;
import com.ankush.iot.platform.tenant.repository.OrganizationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RoleService {

    private final CurrentUser currentUser;
    private final RoleRepository roleRepository;
    private final AppUserRepository appUserRepository;
    private final OrganizationRepository organizationRepository;

    public List<RoleResponse> list() {
        Long orgId = currentUser.requireOrgId();
        List<Role> roles = roleRepository.findAllByOrgIdOrderBySystemDescNameAsc(orgId);
        if (roles.isEmpty()) {
            return List.of();
        }

        List<Long> roleIds = roles.stream().map(Role::getId).toList();
        Map<Long, Long> userCounts = new HashMap<>();
        for (Object[] row : appUserRepository.countUsersByRoleIds(roleIds)) {
            userCounts.put((Long) row[0], (Long) row[1]);
        }

        return roles.stream()
                .map(role -> RoleResponse.from(role, userCounts.getOrDefault(role.getId(), 0L)))
                .toList();
    }

    public RoleResponse get(Long id) {
        Long orgId = currentUser.requireOrgId();
        Role role = findRoleOrThrow(id, orgId);
        return RoleResponse.from(role, appUserRepository.countByRoleId(role.getId()));
    }

    @Transactional
    public RoleResponse create(RoleCreateRequest req) {
        Long orgId = currentUser.requireOrgId();
        String trimmedName = req.name().trim();

        if (roleRepository.existsByOrgIdAndNameIgnoreCase(orgId, trimmedName)) {
            throw new ConflictException("Role with name '" + trimmedName + "' already exists in this organization");
        }

        validatePermissionsForOrg(orgId, req.permissions());

        Role saved = roleRepository.save(new Role(
                orgId,
                trimmedName,
                trimToNull(req.description()),
                false,
                req.permissions()
        ));

        return RoleResponse.from(saved, 0L);
    }

    @Transactional
    public RoleResponse update(Long id, RoleUpdateRequest req) {
        Long orgId = currentUser.requireOrgId();
        Role role = findRoleOrThrow(id, orgId);

        if (role.isSystem()) {
            throw new BadRequestException("System roles cannot be modified");
        }

        String trimmedName = req.name().trim();
        if (roleRepository.existsByOrgIdAndNameIgnoreCaseAndIdNot(orgId, trimmedName, id)) {
            throw new ConflictException("Role with name '" + trimmedName + "' already exists in this organization");
        }

        validatePermissionsForOrg(orgId, req.permissions());

        role.setName(trimmedName);
        role.setDescription(trimToNull(req.description()));
        role.replacePermissions(req.permissions());

        Role saved = roleRepository.saveAndFlush(role);
        return RoleResponse.from(saved, appUserRepository.countByRoleId(id));
    }

    @Transactional
    public void delete(Long id) {
        Long orgId = currentUser.requireOrgId();
        Role role = findRoleOrThrow(id, orgId);

        if (role.isSystem()) {
            throw new BadRequestException("System roles cannot be deleted");
        }
        if (appUserRepository.existsByRoleId(id)) {
            throw new ConflictException("Cannot delete role while users are assigned to it");
        }

        roleRepository.delete(role);
    }

    private Role findRoleOrThrow(Long id, Long orgId) {
        return roleRepository.findByIdAndOrgId(id, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Role", id));
    }

    private void validatePermissionsForOrg(Long orgId, Set<Permission> permissions) {
        if (permissions.stream().anyMatch(Objects::isNull)) {
            throw new BadRequestException("Permissions must not contain null values");
        }

        Organization org = organizationRepository.findById(orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Organization", orgId));
        Set<Feature> entitlements = org.getEntitlements();

        for (Permission permission : permissions) {
            if (!permission.isAllowedFor(entitlements)) {
                throw new BadRequestException(
                        "Permission '" + permission.name() + "' requires feature "
                                + permission.getFeature() + " which is not enabled for this organization"
                );
            }
        }
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
