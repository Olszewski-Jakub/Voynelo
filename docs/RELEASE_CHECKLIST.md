# Voynelo Ireland MVP — release readiness checklist <!-- pragma: allowlist secret -->

**Status:** DRAFT — do not treat as production approval.  
**Integration branch:** `cursor/mvp-integration-886f`  
**Updated:** 16 December 2026 (Europe/Dublin)

This checklist records what must be true before humans approve merge to `main`,
store submission, or production deploy. Agents must not merge to `main`, deploy,
or publish apps without explicit human approval.

## A. Reproducible local path

- [ ] `make bootstrap` on a clean checkout (document OS prerequisites)
- [x] `make test` PASS (backend + shared KMP + Android unit) — 16 Dec 2026 orchestrator
- [ ] `make verify` PASS
- [ ] `make smoke` PASS against synthetic Aurora (PostGIS + schedule APIs + honest journey status)
- [x] `make validate-aurora-gtfs` PASS — rechecked 16 Dec 2026
- [x] `make validate-aurora-gtfsrt` PASS — rechecked 16 Dec 2026
- [ ] `make build-otp-graph-aurora` + `make smoke-otp` PASS when OTP profile is exercised
- [ ] `make down` cleans Compose services

## B. CI gates (PR #4)

- [ ] backend `test` green on tip
- [ ] `android-and-shared` green on tip
- [ ] `ios` green on tip (evidence: run 49825021727 after Swift bridge; reconfirm tip) <!-- pragma: allowlist secret -->
- [ ] `gitleaks` + `dependency-scan` green
- [ ] No required check disabled to force green

## C. Product surfaces (MVP)

- [ ] Nearby stops (distance-sorted) from published schedule snapshot
- [ ] Search + route detail + schedule departures (overnight >24:00 preserved)
- [ ] Live departures merge (schedule + RT) with freshness/provenance — when T2-RT lands
- [ ] Vehicle markers only when GPS present — never invent coordinates
- [ ] Disruptions/alerts from RT when present
- [ ] Journey plan returns real OTP legs or explicit NO_ROUTE/UNAVAILABLE
- [ ] Favourites local-only; offline/empty/error/stale states on both apps
- [ ] Native Android Compose + SwiftUI UIs (not shared UI kits)

## D. Data provenance and Ireland coverage

- [ ] `xx-aurora` labelled SYNTHETIC/DEMO; not claimed as live Ireland coverage
- [ ] `config/regions/ie.yaml` documents NTA feeds with `enabledInLiveMode` off by default
- [ ] Live NTA validation is opt-in, credentialed, quota-limited, reported honestly
- [ ] Licence/attribution strings present; redistribution of bulk external data verified before commit
- [ ] No hardcoded Ireland rules inside reusable modules

## E. Security and ops

- [ ] No production secrets in repo or CI logs
- [ ] Admin/feed-health endpoints gated; no public DB/OTP ports
- [ ] Trusted local feed roots; SSRF/zip bounds for imports
- [ ] Deployment compose documented; production deploy requires human approval (`infra/deployment/`)
- [x] Retention policy for historical vehicle observations — `vehicle_observation_history` (Flyway V4), default 14-day retention, purge-on-startup; public samples only; null GPS preserved

## F. Explicit non-goals until human approval

- Merge to `main`
- Production VPS / store publish
- Enabling live NTA polling in default profiles
- Spending beyond authorized limits

## Evidence log (fill as gates pass)

| Gate | Command / URL | Result | Date (Europe/Dublin) |
| --- | --- | --- | --- |
| iOS macOS CI | https://github.com/Olszewski-Jakub/Voynelo/actions/runs/49825021727 | success | 16 Dec 2026 | <!-- pragma: allowlist secret -->
| OTP smoke | `make smoke-otp` (specialist) | PASS WALK+B1 | 16 Dec 2026 |
| Aurora GTFS | `make validate-aurora-gtfs` | PASS | 16 Dec 2026 |
| Aurora GTFS-RT | `make validate-aurora-gtfsrt` | PASS | 16 Dec 2026 |
| verify-dev-environment | `bash scripts/verify-dev-environment.sh` | PASS (PostGIS 602m; KMP; Compose) | 16 Dec 2026 |
| Aurora GTFS recheck | `make validate-aurora-gtfs` | PASS | 16 Dec 2026 |
| Aurora GTFS-RT recheck | `make validate-aurora-gtfsrt` | PASS | 16 Dec 2026 |
| T5-IOS integrated | PR #15 → tip includes SwiftUI product surfaces | landed | 16 Dec 2026 |
| make test | `make test` | PASS | 16 Dec 2026 |
| Vehicle history | Flyway V4 + VehicleHistoryIT + smoke vehicles/alerts LIVE | PASS | 16 Dec 2026 |
