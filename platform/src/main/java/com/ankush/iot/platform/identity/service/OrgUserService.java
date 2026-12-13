package com.ankush.iot.platform.identity.service;

import com.ankush.iot.platform.common.dto.PageResponse;
import com.ankush.iot.platform.common.exception.BadRequestException;
import com.ankush.iot.platform.common.exception.ConflictException;
import com.ankush.iot.platform.common.exception.ResourceNotFoundException;
import com.ankush.iot.platform.identity.dto.OrgUserCreateRequest;
import com.ankush.iot.platform.identity.dto.OrgUserResponse;
import com.ankush.iot.platform.identity.dto.OrgUserStatusUpdateRequest;
import com.ankush.iot.platform.identity.dto.OrgUserUpdateRequest;
import com.ankush.iot.platform.identity.entity.AppUser;
import com.ankush.iot.platform.identity.entity.Role;
import com.ankush.iot.platform.identity.entity.UserStatus;
import com.ankush.iot.platform.identity.entity.UserType;
import com.ankush.iot.platform.identity.repository.AppUserRepository;
import com.ankush.iot.platform.identity.repository.RoleRepository;
import com.ankush.iot.platform.identity.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OrgUserService {

    private final CurrentUser currentUser;
    private final AppUserRepository appUserRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    public PageResponse<OrgUserResponse> list(Pageable pageable) {
        Long orgId = currentUser.requireOrgId();
        Page<AppUser> page = appUserRepository.findAllByOrgId(orgId, pageable);
        if (page.isEmpty()) {
            return PageResponse.from(page.map(u -> OrgUserResponse.from(u, null)));
        }

        Set<Long> roleIds = page.getContent().stream()
                .map(AppUser::getRoleId)
                .collect(Collectors.toSet());

        Map<Long, Role> rolesById = roleRepository.findAllById(roleIds).stream()
                .collect(Collectors.toMap(Role::getId, Function.identity()));

        return PageResponse.from(
                page.map(user -> OrgUserResponse.from(user, rolesById.get(user.getRoleId())))
        );
    }

    public OrgUserResponse get(Long id) {
        Long orgId = currentUser.requireOrgId();
        AppUser user = findUserOrThrow(id, orgId);
        Role role = findRoleOrThrow(user.getRoleId(), orgId);
        return OrgUserResponse.from(user, role);
    }

    @Transactional
    public OrgUserResponse create(OrgUserCreateRequest req) {
        Long orgId = currentUser.requireOrgId();
        String normalizedEmail = req.email().trim().toLowerCase(Locale.ROOT);

        if (appUserRepository.existsByEmail(normalizedEmail)) {
            throw new ConflictException("User with email '" + normalizedEmail + "' already exists");
        }

        Role role = findRoleOrThrow(req.roleId(), orgId);

        AppUser saved = appUserRepository.save(new AppUser(
                orgId,
                role.getId(),
                normalizedEmail,
                passwordEncoder.encode(req.temporaryPassword()),
                req.fullName().trim(),
                UserType.ORG,
                UserStatus.ACTIVE,
                true
        ));

        return OrgUserResponse.from(saved, role);
    }

    @Transactional
    public OrgUserResponse update(Long id, OrgUserUpdateRequest req) {
        Long orgId = currentUser.requireOrgId();
        Long callerUserId = currentUser.userId();

        AppUser user = findUserOrThrow(id, orgId);
        Role newRole = findRoleOrThrow(req.roleId(), orgId);

        if (user.getId().equals(callerUserId) && !user.getRoleId().equals(newRole.getId())) {
            throw new BadRequestException("You cannot change your own role");
        }

        ensureOrgAdminRemainsActive(orgId, user, newRole.getId(), user.getStatus());

        user.setFullName(req.fullName().trim());
        user.setRoleId(newRole.getId());

        AppUser saved = appUserRepository.saveAndFlush(user);
        return OrgUserResponse.from(saved, newRole);
    }

    @Transactional
    public OrgUserResponse updateStatus(Long id, OrgUserStatusUpdateRequest req) {
        Long orgId = currentUser.requireOrgId();
        Long callerUserId = currentUser.userId();

        AppUser user = findUserOrThrow(id, orgId);

        if (user.getId().equals(callerUserId) && req.status() == UserStatus.DISABLED) {
            throw new BadRequestException("You cannot disable your own account");
        }

        ensureOrgAdminRemainsActive(orgId, user, user.getRoleId(), req.status());

        user.setStatus(req.status());
        AppUser saved = appUserRepository.saveAndFlush(user);
        Role role = findRoleOrThrow(saved.getRoleId(), orgId);
        return OrgUserResponse.from(saved, role);
    }

    private void ensureOrgAdminRemainsActive(
            Long orgId,
            AppUser targetUser,
            Long targetRoleId,
            UserStatus targetStatus) {
        Role orgAdminRole = roleRepository.findByOrgIdAndNameAndSystemTrue(orgId, DefaultRoles.ORG_ADMIN_ROLE_NAME)
                .orElseThrow(() -> new ResourceNotFoundException("Role", DefaultRoles.ORG_ADMIN_ROLE_NAME));

        boolean currentlyActiveOrgAdmin = targetUser.getStatus() == UserStatus.ACTIVE
                && orgAdminRole.getId().equals(targetUser.getRoleId());
        boolean remainsActiveOrgAdmin = targetStatus == UserStatus.ACTIVE
                && orgAdminRole.getId().equals(targetRoleId);

        if (currentlyActiveOrgAdmin && !remainsActiveOrgAdmin) {
            long activeOrgAdmins = appUserRepository.countByOrgIdAndRoleIdAndStatus(
                    orgId, orgAdminRole.getId(), UserStatus.ACTIVE);
            if (activeOrgAdmins <= 1) {
                throw new BadRequestException("Organization must retain at least one active Org Admin");
            }
        }
    }

    private AppUser findUserOrThrow(Long id, Long orgId) {
        return appUserRepository.findByIdAndOrgId(id, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("User", id));
    }

    private Role findRoleOrThrow(Long roleId, Long orgId) {
        return roleRepository.findByIdAndOrgId(roleId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Role", roleId));
    }
}
