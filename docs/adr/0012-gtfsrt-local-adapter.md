# ADR 0012 — Local GTFS-RT adapter, freshness, and departure merge

## Status

Accepted (Phase 2 / T2-RT)

## Context

Phase 1 published GTFS schedule snapshots and schedule-only departures. Synthetic
Aurora GTFS-RT protobuf packs exist under `fixtures/synthetic/aurora/gtfsrt/`. <!-- pragma: allowlist secret -->
Departures must merge official trip updates honestly: apply delay/cancel when
fresh, reject STALE feeds, never invent GPS or ETAs, and keep live NTA polling off.

## Decision

1. **Module `backend/realtime`** parses GTFS-RT `FeedMessage` via pinned
   `org.mobilitydata:gtfs-realtime-bindings` from trusted local `file:` paths only
   (same trusted roots as schedule import: `fixtures/`, `config/`). <!-- pragma: allowlist secret -->
2. **Freshness** compares feed header timestamp to registry
   `proposedMaxAgeSeconds`. Older than threshold → `FreshnessState.STALE`.
   Fixture demos may pin `voynelo.realtime.evaluation-instant` near the pack <!-- pragma: allowlist secret -->
   header so CI is deterministic; unset means wall clock (live/prod).
3. **Trip matching** keys on `trip_id` + `start_date` (service date) against the
   published static feed referenced by `staticFeedRef`.
4. **Departures** (`DeparturesMergeService`) start from schedule rows, then:
   - apply official delay as `LIVE_OPERATOR` with provenance `gtfs-rt-trip-update`
   - mark `CANCELED` trips as `CANCELLED`
   - leave schedule `SCHEDULED` when RT is absent or STALE (stale rejected)
5. **Vehicles** omit entities without a position field — no fabricated markers.
   A vehicle with `start_date` is kept only when that date matches the agency
   service date. A vehicle whose published trip does not operate that day is
   omitted. Aurora demo vehicle trips omit `start_date` so the labelled GPS
   marker can appear on dates the weekday trip runs.
6. **Alerts** exposed from local packs; STALE feeds withhold alerts.
   An alert is returned only when the current wall-clock time falls inside at
   least one published active period. A missing period stays active. The Aurora
   demo alert window covers the 2026 calendar year; feed freshness still uses
   the pinned header timestamp.
7. **Feed health** reports load outcomes through `FeedImportStatusReporter`
   (source vs received timestamps). No live HTTP polling.

## Consequences

- OpenAPI advances to `1.3.0-phase2-realtime` with vehicles/alerts paths and
  merged departures semantics.
- Capabilities advertise `live_vehicles` and `disruptions` as local-pack only;
  notes still state live feeds are unverified.
- Aurora trip-update fixtures omit `start_date`, so the labelled delay and <!-- pragma: allowlist secret -->
  cancellation apply on the service dates those demo trips run.
- Live NTA remains disabled; enabling it is a separate opt-in milestone.
