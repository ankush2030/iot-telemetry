-- ===== Master list of data points =====
CREATE TABLE data_point (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    key          VARCHAR(50)  NOT NULL,
    name         VARCHAR(100) NOT NULL,
    description  TEXT,
    data_type    VARCHAR(20)  NOT NULL,
    created_at   TIMESTAMPTZ  NOT NULL,
    updated_at   TIMESTAMPTZ  NOT NULL,
    CONSTRAINT uq_data_point_key        UNIQUE (key),
    CONSTRAINT ck_data_point_key_format CHECK (key ~ '^[a-z][a-z0-9_]{1,49}$'),
    CONSTRAINT ck_data_point_data_type  CHECK (data_type IN ('NUMBER', 'BOOLEAN', 'STRING', 'ENUM'))
);

-- ===== Asset types =====
CREATE TABLE asset_type (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    key          VARCHAR(50)  NOT NULL,
    name         VARCHAR(100) NOT NULL,
    description  TEXT,
    created_at   TIMESTAMPTZ  NOT NULL,
    updated_at   TIMESTAMPTZ  NOT NULL,
    CONSTRAINT uq_asset_type_key        UNIQUE (key),
    CONSTRAINT ck_asset_type_key_format CHECK (key ~ '^[a-z][a-z0-9_]{1,49}$')
);

-- ===== Which data points an asset type has, with per-type attributes =====
CREATE TABLE asset_type_data_point (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    asset_type_id  BIGINT      NOT NULL REFERENCES asset_type (id),
    data_point_id  BIGINT      NOT NULL REFERENCES data_point (id),
    unit           VARCHAR(20),
    min_value      NUMERIC,
    max_value      NUMERIC,
    allowed_values JSONB,
    created_at     TIMESTAMPTZ NOT NULL,
    updated_at     TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_atdp_asset_type_data_point UNIQUE (asset_type_id, data_point_id),
    CONSTRAINT ck_atdp_min_le_max CHECK (min_value IS NULL OR max_value IS NULL OR min_value <= max_value)
);

-- Unique (asset_type_id, data_point_id) already indexes lookups by asset_type_id.
-- This one makes "is this data point used anywhere?" fast.
CREATE INDEX idx_atdp_data_point_id ON asset_type_data_point (data_point_id);