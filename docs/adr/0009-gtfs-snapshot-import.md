# ADR 0009 — Atomic GTFS schedule snapshots

## Status

Accepted (Phase 1 / T1-ING)

## Context

Schedule APIs need canonical GTFS entities in PostGIS without leaving partial
imports visible when parsing fails. Live provider downloads remain disabled.

## Decision

- Store schedule rows under `gtfs_snapshots` with statuses
  `DRAFT` → `PUBLISHED` / `SUPERSEDED` / `FAILED`.
- Import runs in a single DB transaction: write DRAFT rows, supersede the
  previous PUBLISHED snapshot, then mark the new snapshot PUBLISHED.
- On failure the transaction rolls back so no partial snapshot remains and the
  prior PUBLISHED revision stays queryable.
- Canonical entity ids are `providerId/feedId/externalId`.
- Local `file:` GTFS directories/zips under trusted roots (`fixtures/`, `config/`)  # pragma: allowlist secret
  are imported; remote HTTP(S) fetches are not performed while live polling is
  off. ZIP size is bounded; CSV parsing only (no XML/XXE surface).
- Startup import discovers `GTFS_SCHEDULE` feeds with local `file:` URLs from
  the region registry (e.g. Aurora `dist/aurora-gtfs.zip`).

## Consequences

- Nearby/search/route/departures read only `PUBLISHED` snapshots.
- Failed imports are safe to retry.
- Fixture pack ownership stays with T1-GTFS; ingestion consumes the zip as-is.  # pragma: allowlist secret
