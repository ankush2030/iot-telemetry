CREATE TABLE organization (
    id               BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    key              VARCHAR(50)  NOT NULL,
    name             VARCHAR(100) NOT NULL,
    status           VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE',
    device_limit     INT          NOT NULL,
    alert_rule_limit INT          NOT NULL,
    created_at       TIMESTAMPTZ  NOT NULL,
    updated_at       TIMESTAMPTZ  NOT NULL,
    CONSTRAINT uq_organization_key              UNIQUE (key),
    CONSTRAINT ck_organization_key_format       CHECK (key ~ '^[a-z][a-z0-9_]{1,49}$'),
    CONSTRAINT ck_organization_status           CHECK (status IN ('ACTIVE', 'SUSPENDED')),
    CONSTRAINT ck_organization_device_limit     CHECK (device_limit >= 0),
    CONSTRAINT ck_organization_alert_rule_limit CHECK (alert_rule_limit >= 0)
);

CREATE TABLE org_entitlement (
    org_id  BIGINT      NOT NULL REFERENCES organization (id) ON DELETE CASCADE,
    feature VARCHAR(30) NOT NULL,
    CONSTRAINT pk_org_entitlement         PRIMARY KEY (org_id, feature),
    CONSTRAINT ck_org_entitlement_feature CHECK (feature IN ('ASSETS', 'TELEMETRY', 'DASHBOARD', 'ALERTING'))
);

ALTER TABLE app_user
    ADD CONSTRAINT fk_app_user_org FOREIGN KEY (org_id) REFERENCES organization (id);
