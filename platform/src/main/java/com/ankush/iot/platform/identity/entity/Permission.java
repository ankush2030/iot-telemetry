package com.ankush.iot.platform.identity.entity;

import com.ankush.iot.platform.common.security.Feature;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Set;

@Getter
@RequiredArgsConstructor
public enum Permission {
    USERS_READ(Feature.CORE, "View organization users"),
    USERS_MANAGE(Feature.CORE, "Create, update, and enable or disable organization users"),
    ROLES_READ(Feature.CORE, "View organization roles and available permissions"),
    ROLES_MANAGE(Feature.CORE, "Create, update, and delete custom organization roles"),
    ASSETS_READ(Feature.ASSETS, "View assets and device metadata"),
    ASSETS_WRITE(Feature.ASSETS, "Create, update, and delete assets"),
    DEVICE_CREDENTIALS_MANAGE(Feature.ASSETS, "Manage device credentials and tokens"),
    TELEMETRY_READ(Feature.TELEMETRY, "Query device telemetry data"),
    DASHBOARD_VIEW(Feature.DASHBOARD, "View dashboards and widgets"),
    ALERT_RULES_READ(Feature.ALERTING, "View alert rules and triggered alerts"),
    ALERT_RULES_WRITE(Feature.ALERTING, "Create, update, and delete alert rules"),
    ALERTS_ACK(Feature.ALERTING, "Acknowledge and resolve triggered alerts");

    private final Feature feature;
    private final String description;

    public boolean isAllowedFor(Set<Feature> orgEntitlements) {
        return this.feature == Feature.CORE || orgEntitlements.contains(this.feature);
    }
}
