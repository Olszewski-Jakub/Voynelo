-- Bounded public vehicle observation history (GTFS-RT positions only).
-- Never stores user travel history. Coordinates only when present in the feed.

CREATE TABLE vehicle_observation_history (
    id                BIGSERIAL PRIMARY KEY,
    provider_id       TEXT NOT NULL,
    feed_id           TEXT NOT NULL,
    entity_id         TEXT NOT NULL,
    vehicle_id        TEXT,
    vehicle_label     TEXT,
    trip_external_id  TEXT,
    route_external_id TEXT,
    -- Null lat/lon means the feed omitted GPS; do not invent coordinates.
    latitude          DOUBLE PRECISION,
    longitude         DOUBLE PRECISION,
    bearing           REAL,
    freshness         TEXT NOT NULL,
    source_timestamp  TIMESTAMPTZ,
    received_at       TIMESTAMPTZ NOT NULL,
    recorded_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT vehicle_observation_history_coords_chk CHECK (
        (latitude IS NULL AND longitude IS NULL)
        OR (latitude IS NOT NULL AND longitude IS NOT NULL
            AND latitude BETWEEN -90 AND 90
            AND longitude BETWEEN -180 AND 180)
    )
);

CREATE INDEX vehicle_observation_history_received_idx
    ON vehicle_observation_history (received_at);

CREATE INDEX vehicle_observation_history_provider_feed_idx
    ON vehicle_observation_history (provider_id, feed_id, received_at DESC);
