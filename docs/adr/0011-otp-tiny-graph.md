# ADR 0011 — OTP aurora tiny graph (Phase 3) <!-- pragma: allowlist secret -->

## Status

Accepted (Phase 3 / T3-OTP)

## Context

Journey planning must use real OpenTripPlanner itineraries. Building a
nationwide Ireland OSM + GTFS graph is out of scope for the first routing slice
and would pull hundreds of MiB from Geofabrik.

## Decision

1. Ship a **synthetic** College Green–canvas OSM XML
   (`fixtures/synthetic/aurora/osm/aurora-tiny.osm`, ~4 KiB, CC0) together with <!-- pragma: allowlist secret -->
   the existing synthetic Aurora GTFS pack.
2. Build/serve via `make build-otp-graph-aurora` / `make serve-otp-aurora` using
   pinned `opentripplanner/opentripplanner:2.10.0`. Graph artefacts live under
   `data/graphs/aurora/` (gitignored).
3. Wire `OpenTripPlannerRoutingEngine` to OTP GTFS GraphQL (`POST /otp/gtfs/v1`)
   and expose `POST /v1/journeys/plan`. Empty plans are `NO_ROUTE`; down/disabled
   OTP is `UNAVAILABLE`. Never fabricate legs.
4. Prefer scripted `make smoke-otp` over OTP Testcontainers for this milestone
   (OTP image is large; compose/profile smoke is enough).

## Consequences

- Local demo routing works without claiming Ireland-wide coverage or live NTA.
- Replacing the synthetic OSM with a real ODbL clip later is documented; default
  CI/demo paths must not download full-country extracts.
- Compose `otp` profile bind-mounts `./data/graphs/aurora` and requires a prior
  graph build.
