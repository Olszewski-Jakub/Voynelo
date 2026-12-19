# ADR 0010 — Registry validation hardening, attribution, feed health

## Status

Accepted (Phase 1 / T1-REG)

## Context

Phase 0 shipped declarative region manifests and a coverage API, but validation was
minimal, attribution was sparse in API responses, and `feed_health` rows had no
reporter hooks or local diagnostics surface.

## Decision

1. **Manifest validation** rejects invalid HTTPS/file URLs, bad `secretEnv` names,
   missing realtime `staticFeedRef` / `proposedMaxAgeSeconds`, refresh/maxAge bound
   violations, and overlapping feeds that are both `enabledInLiveMode=true`.
2. **Coverage and capabilities** expose attribution, `licenseStatus`, and an honest
   `liveFeedsVerified=false` unless licence status is explicitly `verified` and a <!-- pragma: allowlist secret -->
   live feed is enabled.
3. **Feed health** uses `FeedImportStatusReporter` / `FeedHealthQuery` interfaces for
   ingestion (T1-ING) to call later. Micrometer counters/gauges track import
   outcomes and status counts. Detailed `/v1/internal/feed-health` is gated by
   `voynelo.expose-feed-health-details` (on for local profile only). <!-- pragma: allowlist secret -->
4. When live polling is inactive, synced feeds are marked `DISABLED` in
   `feed_health`. Public `/actuator/health` remains independent and stays UP.

## Consequences

- Invalid manifests fail loudly at load time and in unit tests.
- Clients can show source attribution without implying live verification.
- Ingestion can report import outcomes without owning registry validation.
- No public admin surface; production must keep feed-health details disabled.
