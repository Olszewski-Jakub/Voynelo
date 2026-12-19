-- Optional GTFS platform_code. Missing values stay null; they are never invented.

ALTER TABLE gtfs_stops
    ADD COLUMN platform_code TEXT;
