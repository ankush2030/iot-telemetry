package com.ankush.iot.platform.tenant.dto;

import com.ankush.iot.platform.common.security.Feature;
import com.ankush.iot.platform.tenant.entity.OrgStatus;
import com.ankush.iot.platform.tenant.entity.Organization;

import java.time.Instant;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.stream.Collectors;

public record OrganizationResponse(
        Long id,
        String key,
        String name,
        OrgStatus status,
        int deviceLimit,
        int alertRuleLimit,
        Set<Feature> entitlements,
        long userCount,
        Instant createdAt,
        Instant updatedAt
) {
    public static OrganizationResponse from(Organization org, long userCount) {
        Set<Feature> sortedEntitlements = org.getEntitlements().stream()
                .sorted(Comparator.comparingInt(Feature::ordinal))
                .collect(Collectors.toCollection(LinkedHashSet::new));

        return new OrganizationResponse(
                org.getId(),
                org.getKey(),
                org.getName(),
                org.getStatus(),
                org.getDeviceLimit(),
                org.getAlertRuleLimit(),
                sortedEntitlements,
                userCount,
                org.getCreatedAt(),
                org.getUpdatedAt()
        );
    }
}
