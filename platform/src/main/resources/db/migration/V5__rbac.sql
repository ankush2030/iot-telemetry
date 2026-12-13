CREATE TABLE permission (
    code        VARCHAR(50)  PRIMARY KEY,
    feature     VARCHAR(30)  NOT NULL,
    description VARCHAR(255) NOT NULL,
    CONSTRAINT ck_permission_feature CHECK (feature IN ('CORE', 'ASSETS', 'TELEMETRY', 'DASHBOARD', 'ALERTING'))
);

CREATE TABLE role (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    org_id      BIGINT       NOT NULL REFERENCES organization (id),
    name        VARCHAR(50)  NOT NULL,
    description VARCHAR(255) NULL,
    is_system   BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at  TIMESTAMPTZ  NOT NULL,
    updated_at  TIMESTAMPTZ  NOT NULL,
    CONSTRAINT uq_role_org_name UNIQUE (org_id, name)
);

CREATE TABLE role_permission (
    role_id         BIGINT      NOT NULL REFERENCES role (id) ON DELETE CASCADE,
    permission_code VARCHAR(50) NOT NULL REFERENCES permission (code),
    PRIMARY KEY (role_id, permission_code)
);

ALTER TABLE app_user
    ADD COLUMN role_id BIGINT NULL REFERENCES role (id);

CREATE INDEX idx_app_user_role_id ON app_user (role_id);

INSERT INTO permission (code, feature, description)
VALUES
    ('USERS_READ',                'CORE',      'View organization users'),
    ('USERS_MANAGE',              'CORE',      'Create, update, and enable or disable organization users'),
    ('ROLES_READ',                'CORE',      'View organization roles and available permissions'),
    ('ROLES_MANAGE',              'CORE',      'Create, update, and delete custom organization roles'),
    ('ASSETS_READ',               'ASSETS',    'View assets and device metadata'),
    ('ASSETS_WRITE',              'ASSETS',    'Create, update, and delete assets'),
    ('DEVICE_CREDENTIALS_MANAGE', 'ASSETS',    'Manage device credentials and tokens'),
    ('TELEMETRY_READ',            'TELEMETRY', 'Query device telemetry data'),
    ('DASHBOARD_VIEW',            'DASHBOARD', 'View dashboards and widgets'),
    ('ALERT_RULES_READ',          'ALERTING',  'View alert rules and triggered alerts'),
    ('ALERT_RULES_WRITE',         'ALERTING',  'Create, update, and delete alert rules'),
    ('ALERTS_ACK',                'ALERTING',  'Acknowledge and resolve triggered alerts');

-- Backfill 3 system roles for every existing organization
INSERT INTO role (org_id, name, description, is_system, created_at, updated_at)
SELECT o.id, r.name, r.description, TRUE, NOW(), NOW()
FROM organization o
CROSS JOIN (
    VALUES
        ('Org Admin', 'Full administrative access to the organization'),
        ('Operator',  'Operational access to assets, telemetry, dashboards, and alerts'),
        ('Viewer',    'Read-only access to assets, telemetry, dashboards, and alert rules')
) AS r (name, description);

INSERT INTO role_permission (role_id, permission_code)
SELECT r.id, p.code
FROM role r
CROSS JOIN permission p
WHERE r.is_system = TRUE
  AND r.name = 'Org Admin';

INSERT INTO role_permission (role_id, permission_code)
SELECT r.id, p.code
FROM role r
JOIN permission p ON p.code IN (
    'ASSETS_READ',
    'ASSETS_WRITE',
    'TELEMETRY_READ',
    'DASHBOARD_VIEW',
    'ALERT_RULES_READ',
    'ALERTS_ACK',
    'USERS_READ'
)
WHERE r.is_system = TRUE
  AND r.name = 'Operator';

INSERT INTO role_permission (role_id, permission_code)
SELECT r.id, p.code
FROM role r
JOIN permission p ON p.code IN (
    'ASSETS_READ',
    'TELEMETRY_READ',
    'DASHBOARD_VIEW',
    'ALERT_RULES_READ'
)
WHERE r.is_system = TRUE
  AND r.name = 'Viewer';

-- Assign Org Admin to existing ORG users
UPDATE app_user u
SET role_id = r.id
FROM role r
WHERE u.user_type = 'ORG'
  AND r.org_id = u.org_id
  AND r.is_system = TRUE
  AND r.name = 'Org Admin';

ALTER TABLE app_user
    ADD CONSTRAINT ck_app_user_role_scope CHECK (
        (user_type = 'PLATFORM' AND role_id IS NULL) OR
        (user_type = 'ORG' AND role_id IS NOT NULL)
    );
