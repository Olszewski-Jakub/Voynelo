# ADR 0004 — PostgreSQL / PostGIS

## Status

Accepted (Phase 0)

## Context

Transport geography and later GTFS spatial queries need PostGIS.

## Decision

Use `postgis/postgis:16-3.5` locally via Compose. Flyway owns schema. Phase 0
migrations cover registry foundation only.

## Consequences

- Deterministic fixture DB for CI/smoke <!-- pragma: allowlist secret -->
- Full GTFS tables arrive in Phase 1
