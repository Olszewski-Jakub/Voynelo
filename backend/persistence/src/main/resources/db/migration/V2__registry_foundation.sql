-- Phase 0 registry foundation. Full GTFS schema arrives in Phase 1.

CREATE TABLE regions (
    id              TEXT PRIMARY KEY,
    country_code    CHAR(2) NOT NULL,
    name            TEXT NOT NULL,
    time_zone       TEXT NOT NULL,
    locales         TEXT[] NOT NULL DEFAULT '{}',
    currency        CHAR(3) NOT NULL,
    coverage_policy TEXT NOT NULL,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT regions_country_code_chk CHECK (country_code ~ '^[A-Z]{2}$'),
    CONSTRAINT regions_currency_chk CHECK (currency ~ '^[A-Z]{3}$')
);

CREATE TABLE transport_providers (
    id               TEXT PRIMARY KEY,
    region_id        TEXT NOT NULL REFERENCES regions (id) ON DELETE CASCADE,
    name             TEXT NOT NULL,
    enabled          BOOLEAN NOT NULL DEFAULT TRUE,
    documentation_url TEXT,
    attribution      TEXT,
    license_status   TEXT,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX transport_providers_region_idx ON transport_providers (region_id);

CREATE TABLE feed_definitions (
    id                      TEXT NOT NULL,
    provider_id             TEXT NOT NULL REFERENCES transport_providers (id) ON DELETE CASCADE,
    feed_type               TEXT NOT NULL,
    entity_type             TEXT,
    url                     TEXT,
    static_feed_ref         TEXT,
    enabled_in_live_mode    BOOLEAN NOT NULL DEFAULT FALSE, -- pragma: allowlist secret
    refresh_seconds         INTEGER,
    max_age_seconds         INTEGER,
    secret_env              TEXT,
    capabilities            TEXT[] NOT NULL DEFAULT '{}',
    created_at              TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at              TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (provider_id, id),
    CONSTRAINT feed_definitions_refresh_chk CHECK (refresh_seconds IS NULL OR refresh_seconds >= 1),
    CONSTRAINT feed_definitions_max_age_chk CHECK (max_age_seconds IS NULL OR max_age_seconds >= 1),
    CONSTRAINT feed_definitions_type_chk CHECK (
        feed_type IN ('GTFS_SCHEDULE', 'GTFS_REALTIME', 'NETEX', 'SIRI', 'GBFS', 'CUSTOM')
    )
);

CREATE TABLE feed_versions (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    provider_id     TEXT NOT NULL,
    feed_id         TEXT NOT NULL,
    version_label   TEXT NOT NULL,
    content_hash    TEXT,
    source_url      TEXT,
    fetched_at      TIMESTAMPTZ,
    metadata        JSONB NOT NULL DEFAULT '{}'::jsonb,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT feed_versions_feed_fk
        FOREIGN KEY (provider_id, feed_id) REFERENCES feed_definitions (provider_id, id) ON DELETE CASCADE
);

CREATE UNIQUE INDEX feed_versions_unique_label_idx
    ON feed_versions (provider_id, feed_id, version_label);

CREATE TABLE feed_import_runs (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    provider_id     TEXT NOT NULL,
    feed_id         TEXT NOT NULL,
    feed_version_id UUID REFERENCES feed_versions (id) ON DELETE SET NULL,
    status          TEXT NOT NULL,
    started_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    finished_at     TIMESTAMPTZ,
    error_message   TEXT,
    stats           JSONB NOT NULL DEFAULT '{}'::jsonb,
    CONSTRAINT feed_import_runs_feed_fk
        FOREIGN KEY (provider_id, feed_id) REFERENCES feed_definitions (provider_id, id) ON DELETE CASCADE,
    CONSTRAINT feed_import_runs_status_chk CHECK (
        status IN ('PENDING', 'RUNNING', 'SUCCEEDED', 'FAILED', 'CANCELLED')
    )
);

CREATE INDEX feed_import_runs_feed_idx ON feed_import_runs (provider_id, feed_id, started_at DESC);

CREATE TABLE feed_health (
    provider_id         TEXT NOT NULL,
    feed_id             TEXT NOT NULL,
    status              TEXT NOT NULL,
    last_success_at     TIMESTAMPTZ,
    last_failure_at     TIMESTAMPTZ,
    last_error_message  TEXT,
    consecutive_failures INTEGER NOT NULL DEFAULT 0,
    source_timestamp    TIMESTAMPTZ,
    received_at         TIMESTAMPTZ,
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (provider_id, feed_id),
    CONSTRAINT feed_health_feed_fk
        FOREIGN KEY (provider_id, feed_id) REFERENCES feed_definitions (provider_id, id) ON DELETE CASCADE,
    CONSTRAINT feed_health_status_chk CHECK (
        status IN ('UNKNOWN', 'HEALTHY', 'DEGRADED', 'FAILED', 'DISABLED')
    )
);
