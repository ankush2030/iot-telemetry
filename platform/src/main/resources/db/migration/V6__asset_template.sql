-- ===== Asset templates (selectable subsets of an asset type's data point mappings) =====
CREATE TABLE asset_template (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    asset_type_id BIGINT       NOT NULL REFERENCES asset_type (id),
    key           VARCHAR(50)  NOT NULL,
    name          VARCHAR(100) NOT NULL,
    description   TEXT,
    status        VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE',
    created_at    TIMESTAMPTZ  NOT NULL,
    updated_at    TIMESTAMPTZ  NOT NULL,
    CONSTRAINT uq_asset_template_asset_type_key UNIQUE (asset_type_id, key),
    CONSTRAINT ck_asset_template_key_format     CHECK (key ~ '^[a-z][a-z0-9_]{1,49}$'),
    CONSTRAINT ck_asset_template_status         CHECK (status IN ('ACTIVE', 'ARCHIVED'))
);

-- Unique (asset_type_id, key) already indexes lookups by asset_type_id.

-- ===== Selected asset_type_data_point rows for each asset template =====
CREATE TABLE asset_template_data_point (
    id                       BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    asset_template_id        BIGINT      NOT NULL REFERENCES asset_template (id),
    asset_type_data_point_id BIGINT      NOT NULL REFERENCES asset_type_data_point (id),
    created_at               TIMESTAMPTZ NOT NULL,
    updated_at               TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_asset_template_data_point UNIQUE (asset_template_id, asset_type_data_point_id)
);

-- Unique (asset_template_id, asset_type_data_point_id) already indexes lookups by asset_template_id.
-- This one makes "is this mapping used by any template?" fast for the delete guard.
CREATE INDEX idx_asset_template_data_point_atdp_id ON asset_template_data_point (asset_type_data_point_id);
