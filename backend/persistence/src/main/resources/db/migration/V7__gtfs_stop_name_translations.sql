-- Published GTFS stop_name translations. Missing rows stay unpublished; names are never invented.

CREATE TABLE gtfs_stop_name_translations (
    snapshot_id UUID NOT NULL,
    stop_id     TEXT NOT NULL,
    language    TEXT NOT NULL,
    translation TEXT NOT NULL,
    PRIMARY KEY (snapshot_id, stop_id, language),
    CONSTRAINT gtfs_stop_name_translations_stop_fk
        FOREIGN KEY (snapshot_id, stop_id) REFERENCES gtfs_stops (snapshot_id, stop_id) ON DELETE CASCADE
);

CREATE INDEX gtfs_stop_name_translations_lookup_idx
    ON gtfs_stop_name_translations (lower(translation));
