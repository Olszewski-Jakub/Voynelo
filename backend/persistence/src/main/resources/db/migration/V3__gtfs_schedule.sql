-- Phase 1 GTFS schedule canonical tables. Snapshots enable atomic publish.

CREATE TABLE gtfs_snapshots (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    provider_id     TEXT NOT NULL,
    feed_id         TEXT NOT NULL,
    version_label   TEXT NOT NULL,
    content_hash    TEXT,
    status          TEXT NOT NULL,
    source_uri      TEXT,
    stats           JSONB NOT NULL DEFAULT '{}'::jsonb,
    error_message   TEXT,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    published_at    TIMESTAMPTZ,
    CONSTRAINT gtfs_snapshots_feed_fk
        FOREIGN KEY (provider_id, feed_id) REFERENCES feed_definitions (provider_id, id) ON DELETE CASCADE,
    CONSTRAINT gtfs_snapshots_status_chk CHECK (
        status IN ('DRAFT', 'PUBLISHED', 'FAILED', 'SUPERSEDED')
    )
);

CREATE UNIQUE INDEX gtfs_snapshots_one_published_idx
    ON gtfs_snapshots (provider_id, feed_id)
    WHERE status = 'PUBLISHED';

CREATE INDEX gtfs_snapshots_feed_idx ON gtfs_snapshots (provider_id, feed_id, created_at DESC);

CREATE TABLE gtfs_agencies (
    snapshot_id     UUID NOT NULL REFERENCES gtfs_snapshots (id) ON DELETE CASCADE,
    agency_id       TEXT NOT NULL,
    agency_name     TEXT NOT NULL,
    agency_url      TEXT,
    agency_timezone TEXT NOT NULL,
    PRIMARY KEY (snapshot_id, agency_id)
);

CREATE TABLE gtfs_stops (
    snapshot_id     UUID NOT NULL REFERENCES gtfs_snapshots (id) ON DELETE CASCADE,
    stop_id         TEXT NOT NULL,
    canonical_id    TEXT NOT NULL,
    stop_code       TEXT,
    stop_name       TEXT NOT NULL,
    stop_desc       TEXT,
    stop_lat        DOUBLE PRECISION,
    stop_lon        DOUBLE PRECISION,
    location        geography(Point, 4326),
    location_type   INTEGER NOT NULL DEFAULT 0,
    parent_station  TEXT,
    PRIMARY KEY (snapshot_id, stop_id)
);

CREATE UNIQUE INDEX gtfs_stops_canonical_uidx ON gtfs_stops (snapshot_id, canonical_id);
CREATE INDEX gtfs_stops_canonical_lookup_idx ON gtfs_stops (canonical_id);
CREATE INDEX gtfs_stops_name_idx ON gtfs_stops (lower(stop_name));
CREATE INDEX gtfs_stops_geo_idx ON gtfs_stops USING GIST (location);

CREATE TABLE gtfs_routes (
    snapshot_id     UUID NOT NULL REFERENCES gtfs_snapshots (id) ON DELETE CASCADE,
    route_id        TEXT NOT NULL,
    canonical_id    TEXT NOT NULL,
    agency_id       TEXT,
    route_short_name TEXT,
    route_long_name TEXT,
    route_desc      TEXT,
    route_type      INTEGER NOT NULL,
    route_url       TEXT,
    route_color     TEXT,
    route_text_color TEXT,
    PRIMARY KEY (snapshot_id, route_id)
);

CREATE UNIQUE INDEX gtfs_routes_canonical_uidx ON gtfs_routes (snapshot_id, canonical_id);
CREATE INDEX gtfs_routes_canonical_lookup_idx ON gtfs_routes (canonical_id);
CREATE INDEX gtfs_routes_name_idx ON gtfs_routes (lower(coalesce(route_short_name, '')), lower(coalesce(route_long_name, '')));

CREATE TABLE gtfs_calendar (
    snapshot_id     UUID NOT NULL REFERENCES gtfs_snapshots (id) ON DELETE CASCADE,
    service_id      TEXT NOT NULL,
    monday          BOOLEAN NOT NULL,
    tuesday         BOOLEAN NOT NULL,
    wednesday       BOOLEAN NOT NULL,
    thursday        BOOLEAN NOT NULL,
    friday          BOOLEAN NOT NULL,
    saturday        BOOLEAN NOT NULL,
    sunday          BOOLEAN NOT NULL,
    start_date      DATE NOT NULL,
    end_date        DATE NOT NULL,
    PRIMARY KEY (snapshot_id, service_id)
);

CREATE TABLE gtfs_calendar_dates (
    snapshot_id     UUID NOT NULL REFERENCES gtfs_snapshots (id) ON DELETE CASCADE,
    service_id      TEXT NOT NULL,
    date            DATE NOT NULL,
    exception_type  INTEGER NOT NULL,
    PRIMARY KEY (snapshot_id, service_id, date),
    CONSTRAINT gtfs_calendar_dates_type_chk CHECK (exception_type IN (1, 2))
);

CREATE TABLE gtfs_shapes (
    snapshot_id         UUID NOT NULL REFERENCES gtfs_snapshots (id) ON DELETE CASCADE,
    shape_id            TEXT NOT NULL,
    shape_pt_sequence   INTEGER NOT NULL,
    shape_pt_lat        DOUBLE PRECISION NOT NULL,
    shape_pt_lon        DOUBLE PRECISION NOT NULL,
    shape_dist_traveled DOUBLE PRECISION,
    location            geography(Point, 4326) NOT NULL,
    PRIMARY KEY (snapshot_id, shape_id, shape_pt_sequence)
);

CREATE INDEX gtfs_shapes_shape_idx ON gtfs_shapes (snapshot_id, shape_id);

CREATE TABLE gtfs_trips (
    snapshot_id     UUID NOT NULL REFERENCES gtfs_snapshots (id) ON DELETE CASCADE,
    trip_id         TEXT NOT NULL,
    canonical_id    TEXT NOT NULL,
    route_id        TEXT NOT NULL,
    service_id      TEXT NOT NULL,
    trip_headsign   TEXT,
    trip_short_name TEXT,
    direction_id    INTEGER,
    block_id        TEXT,
    shape_id        TEXT,
    wheelchair_accessible INTEGER,
    bikes_allowed   INTEGER,
    PRIMARY KEY (snapshot_id, trip_id),
    CONSTRAINT gtfs_trips_route_fk
        FOREIGN KEY (snapshot_id, route_id) REFERENCES gtfs_routes (snapshot_id, route_id) ON DELETE CASCADE
);

CREATE UNIQUE INDEX gtfs_trips_canonical_uidx ON gtfs_trips (snapshot_id, canonical_id);
CREATE INDEX gtfs_trips_service_idx ON gtfs_trips (snapshot_id, service_id);
CREATE INDEX gtfs_trips_route_idx ON gtfs_trips (snapshot_id, route_id);

CREATE TABLE gtfs_stop_times (
    snapshot_id             UUID NOT NULL REFERENCES gtfs_snapshots (id) ON DELETE CASCADE,
    trip_id                 TEXT NOT NULL,
    stop_sequence           INTEGER NOT NULL,
    stop_id                 TEXT NOT NULL,
    arrival_time            TEXT,
    departure_time          TEXT,
    arrival_time_seconds    INTEGER,
    departure_time_seconds  INTEGER,
    stop_headsign           TEXT,
    pickup_type             INTEGER,
    drop_off_type           INTEGER,
    shape_dist_traveled     DOUBLE PRECISION,
    timepoint               INTEGER,
    PRIMARY KEY (snapshot_id, trip_id, stop_sequence),
    CONSTRAINT gtfs_stop_times_trip_fk
        FOREIGN KEY (snapshot_id, trip_id) REFERENCES gtfs_trips (snapshot_id, trip_id) ON DELETE CASCADE,
    CONSTRAINT gtfs_stop_times_stop_fk
        FOREIGN KEY (snapshot_id, stop_id) REFERENCES gtfs_stops (snapshot_id, stop_id) ON DELETE CASCADE
);

CREATE INDEX gtfs_stop_times_stop_idx ON gtfs_stop_times (snapshot_id, stop_id, departure_time_seconds);
CREATE INDEX gtfs_stop_times_trip_idx ON gtfs_stop_times (snapshot_id, trip_id, stop_sequence);
