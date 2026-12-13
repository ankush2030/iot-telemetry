package com.ankush.iot.platform.identity.service;

import com.ankush.iot.platform.identity.entity.Permission;
import com.ankush.iot.platform.identity.entity.Role;
import com.ankush.iot.platform.identity.repository.RoleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

@Component
@RequiredArgsConstructor
public class DefaultRoles {

    public static final String ORG_ADMIN_ROLE_NAME = "Org Admin";

    private final RoleRepository roleRepository;

    @Transactional
    public Role createDefaultRolesForOrg(Long orgId) {
        Role orgAdmin = new Role(
                orgId,
                ORG_ADMIN_ROLE_NAME,
                "Full administrative access to the organization",
                true,
                EnumSet.allOf(Permission.class)
        );

        Role operator = new Role(
                orgId,
                "Operator",
                "Operational access to assets, telemetry, dashboards, and alerts",
                true,
                Set.of(
                        Permission.ASSETS_READ,
                        Permission.ASSETS_WRITE,
                        Permission.TELEMETRY_READ,
                        Permission.DASHBOARD_VIEW,
                        Permission.ALERT_RULES_READ,
                        Permission.ALERTS_ACK,
                        Permission.USERS_READ
                )
        );

        Role viewer = new Role(
                orgId,
                "Viewer",
                "Read-only access to assets, telemetry, dashboards, and alert rules",
                true,
                Set.of(
                        Permission.ASSETS_READ,
                        Permission.TELEMETRY_READ,
                        Permission.DASHBOARD_VIEW,
                        Permission.ALERT_RULES_READ
                )
        );

        roleRepository.saveAll(List.of(orgAdmin, operator, viewer));
        return orgAdmin;
    }
}
