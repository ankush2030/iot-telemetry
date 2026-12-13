package com.ankush.iot.platform.tenant.service;

import com.ankush.iot.platform.common.dto.PageResponse;
import com.ankush.iot.platform.common.exception.BadRequestException;
import com.ankush.iot.platform.common.exception.ConflictException;
import com.ankush.iot.platform.common.exception.ResourceNotFoundException;
import com.ankush.iot.platform.common.security.Feature;
import com.ankush.iot.platform.identity.entity.AppUser;
import com.ankush.iot.platform.identity.entity.Role;
import com.ankush.iot.platform.identity.entity.UserStatus;
import com.ankush.iot.platform.identity.entity.UserType;
import com.ankush.iot.platform.identity.repository.AppUserRepository;
import com.ankush.iot.platform.identity.service.DefaultRoles;
import com.ankush.iot.platform.tenant.dto.OnboardOrganizationRequest;
import com.ankush.iot.platform.tenant.dto.OnboardOrganizationResponse;
import com.ankush.iot.platform.tenant.dto.OrganizationResponse;
import com.ankush.iot.platform.tenant.dto.OrganizationStatusUpdateRequest;
import com.ankush.iot.platform.tenant.dto.OrganizationUpdateRequest;
import com.ankush.iot.platform.tenant.entity.OrgStatus;
import com.ankush.iot.platform.tenant.entity.Organization;
import com.ankush.iot.platform.tenant.repository.OrganizationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OrganizationService {

    private final OrganizationRepository organizationRepository;
    private final AppUserRepository appUserRepository;
    private final DefaultRoles defaultRoles;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public OnboardOrganizationResponse onboard(OnboardOrganizationRequest req) {
        validateEntitlements(req.entitlements());

        if (organizationRepository.existsByKey(req.key())) {
            throw new ConflictException("Organization with key '" + req.key() + "' already exists");
        }

        String normalizedEmail = req.admin().email().trim().toLowerCase(Locale.ROOT);
        if (appUserRepository.existsByEmail(normalizedEmail)) {
            throw new ConflictException("User with email '" + normalizedEmail + "' already exists");
        }

        Organization org = organizationRepository.save(new Organization(
                req.key(),
                req.name().trim(),
                OrgStatus.ACTIVE,
                req.deviceLimit(),
                req.alertRuleLimit(),
                req.entitlements()
        ));

        Role orgAdminRole = defaultRoles.createDefaultRolesForOrg(org.getId());

        AppUser admin = appUserRepository.save(new AppUser(
                org.getId(),
                orgAdminRole.getId(),
                normalizedEmail,
                passwordEncoder.encode(req.admin().temporaryPassword()),
                req.admin().fullName().trim(),
                UserType.ORG,
                UserStatus.ACTIVE,
                true
        ));

        return OnboardOrganizationResponse.from(OrganizationResponse.from(org, 1L), admin);
    }

    public PageResponse<OrganizationResponse> list(Pageable pageable) {
        Page<Organization> page = organizationRepository.findAll(pageable);
        if (page.isEmpty()) {
            return PageResponse.from(page.map(org -> OrganizationResponse.from(org, 0L)));
        }

        List<Long> orgIds = page.getContent().stream().map(Organization::getId).toList();
        Map<Long, Long> userCounts = new HashMap<>();
        for (Object[] row : appUserRepository.countUsersByOrgIds(orgIds)) {
            userCounts.put((Long) row[0], (Long) row[1]);
        }

        return PageResponse.from(
                page.map(org -> OrganizationResponse.from(org, userCounts.getOrDefault(org.getId(), 0L)))
        );
    }

    public OrganizationResponse get(Long id) {
        Organization org = findOrThrow(id);
        return OrganizationResponse.from(org, appUserRepository.countByOrgId(id));
    }

    @Transactional
    public OrganizationResponse update(Long id, OrganizationUpdateRequest req) {
        validateEntitlements(req.entitlements());

        Organization org = findOrThrow(id);
        org.setName(req.name().trim());
        org.setDeviceLimit(req.deviceLimit());
        org.setAlertRuleLimit(req.alertRuleLimit());
        org.replaceEntitlements(req.entitlements());

        Organization saved = organizationRepository.saveAndFlush(org);
        return OrganizationResponse.from(saved, appUserRepository.countByOrgId(id));
    }

    @Transactional
    public OrganizationResponse updateStatus(Long id, OrganizationStatusUpdateRequest req) {
        Organization org = findOrThrow(id);
        org.setStatus(req.status());
        Organization saved = organizationRepository.saveAndFlush(org);
        return OrganizationResponse.from(saved, appUserRepository.countByOrgId(id));
    }

    private Organization findOrThrow(Long id) {
        return organizationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Organization", id));
    }

    private void validateEntitlements(Set<Feature> entitlements) {
        if (entitlements.stream().anyMatch(Objects::isNull)) {
            throw new BadRequestException("Entitlements must not contain null values");
        }
        if (entitlements.contains(Feature.CORE)) {
            throw new BadRequestException("CORE is always enabled and cannot be specified as an entitlement");
        }
    }
}
