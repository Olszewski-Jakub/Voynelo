-- Optional GTFS feed_info. Missing publisher stays unpublished; values are never invented.

CREATE TABLE gtfs_feed_info (
    snapshot_id         UUID PRIMARY KEY REFERENCES gtfs_snapshots (id) ON DELETE CASCADE,
    publisher_name      TEXT NOT NULL,
    publisher_url       TEXT,
    feed_lang           TEXT,
    feed_version        TEXT,
    feed_start_date     DATE,
    feed_end_date       DATE
);
