CREATE TABLE app_user (
    id                   BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    org_id               BIGINT       NULL, -- FK to organization added in a later migration
    email                VARCHAR(255) NOT NULL,
    password_hash        VARCHAR(255) NOT NULL,
    full_name            VARCHAR(100) NOT NULL,
    user_type            VARCHAR(20)  NOT NULL,
    status               VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE',
    must_change_password BOOLEAN      NOT NULL DEFAULT FALSE,
    last_login_at        TIMESTAMPTZ  NULL,
    created_at           TIMESTAMPTZ  NOT NULL,
    updated_at           TIMESTAMPTZ  NOT NULL,
    CONSTRAINT uq_app_user_email           UNIQUE (email),
    CONSTRAINT ck_app_user_email_lowercase CHECK (email = lower(email)),
    CONSTRAINT ck_app_user_user_type       CHECK (user_type IN ('PLATFORM', 'ORG')),
    CONSTRAINT ck_app_user_status          CHECK (status IN ('ACTIVE', 'DISABLED')),
    CONSTRAINT ck_app_user_org_scope       CHECK (
        (user_type = 'PLATFORM' AND org_id IS NULL) OR
        (user_type = 'ORG' AND org_id IS NOT NULL)
    )
);

CREATE INDEX idx_app_user_org_id ON app_user (org_id);
