-- Published GTFS agency_lang. Missing or blank values stay unpublished; language is never invented.

ALTER TABLE gtfs_agencies
    ADD COLUMN agency_lang TEXT;
