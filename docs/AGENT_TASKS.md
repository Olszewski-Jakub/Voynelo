# Agent task board <!-- pragma: allowlist secret -->

Updated: 16 December 2026 (Europe/Dublin)
Orchestrator: `bc-d6a865d6-7d9f-46fb-9973-3fd5018b886f`
Integration branch: `cursor/mvp-integration-886f`

## Concurrency

Active specialist slots: integrating T1-ING onto integration (T1-REG + GTFS-RT fixtures already present). <!-- pragma: allowlist secret -->

## Task table

| ID | Phase | Owner | Branch | Status | Depends on | Acceptance |
| --- | --- | --- | --- | --- | --- | --- |
| T0-ENV | 0 | prior setup agent | `cursor/dev-environment-c2f0` | DONE (merged #1) | — | JDK/Android/Docker/PostGIS verify |
| T0-FOUND | 0 | foundation agent | `cursor/phase-0-engineering-foundation-d374` | DONE (merged #2) | T0-ENV | backend/mobile scaffolds, smoke |
| T0-CI | 0 | foundation agent | `cursor/phase-0-ci-fixes-d374` | DONE (merged #3) | T0-FOUND | CI hardening; main CI re-running |
| T1-GTFS | 1 | `bc-ceed9552-56a5-5b70-a3ac-db5c5b35ef2a` | `cursor/phase-1-synthetic-gtfs-886f` | DONE (PR #6 integrated) | T0-FOUND | Complete labelled synthetic GTFS (+ tiny OSM notes) <!-- pragma: allowlist secret --> |
| T1-REG | 1 | `bc-167f672f-a28c-5ac2-a4f9-ec50e27b0f5e` | `cursor/phase-1-registry-health-886f` | DONE (integrated) | T0-FOUND | Manifest hardening, attribution, feed health metrics |
| T1-ING | 1 | `bc-b98accac-818b-55ea-aa76-f92e540bf01c` | `cursor/phase-1-gtfs-ingestion-886f` | INTEGRATING | T0-FOUND + T1-GTFS | Parser, atomic import, PostGIS, schedule APIs <!-- pragma: allowlist secret --> |
| T2-RT | 2 | T2-RT specialist | `cursor/phase-2-gtfsrt-adapter-886f` | PR READY | T1-ING + RT packs | Local GTFS-RT parse/merge; delay/cancel/stale/no-gps |
| T0-IOS | 0/5 | `bc-5c404bbd-6956-5382-b892-fd018b78fb30` | `cursor/phase-0-ios-ci-886f` | RUNNING (PR #5 merged); concurrency fixed | T0-FOUND | INTEGRATING Swift bridge fix (PR #11)|
| T3-OTP | 3 | `bc-5a3f1c29-a120-57ed-8b96-d9d944c38f39` | `cursor/phase-3-otp-tiny-graph-886f` | RUNNING | T1-GTFS | Tiny OTP graph + GraphQL plan smoke; no fabricated legs |

## Wave 1 notes

- Do **not** rebuild Phase 0 modules already on `main`
- Prefer PRs targeting `cursor/mvp-integration-886f` (or `main` if integration not yet pushed)
- Orchestrator integrates validated diffs onto the integration branch locally
- Live NTA polling remains disabled
- Integration already holds T1-REG attribution/feed-health and Phase 2 GTFS-RT fixture packs; T1-ING merge must keep both <!-- pragma: allowlist secret -->

## Orchestrator actions (this session)

- Integrated T1-GTFS PR #6; retargeted `xx-aurora` schedule URL to zip
- Integrated T1-REG registry health / attribution
- Integrated Phase 2 synthetic Aurora GTFS-RT fixture packs <!-- pragma: allowlist secret -->
- Set `ios.yml` cancel-in-progress off so K/N + Xcode jobs survive integrate pushes
- Launched T3-OTP on free slot after T1-GTFS completed
- Merging T1-ING into `cursor/mvp-integration-886f` (combine with REG + RT fixtures) <!-- pragma: allowlist secret -->

## Completed / external (do not reassign)

- Environment install/start/verify scripts
- Modular monolith skeleton, ADRs 0001–0008; T1-REG adds 0010; T1-ING adds 0009
- Coverage / capabilities / routing-status APIs
- KMP coverage loader + Android/iOS coverage UI scaffolds

## T1-REG notes (integrated)

- Attribution + `licenseStatus` + honest `liveFeedsVerified` on coverage/capabilities
- Feed health details: `voynelo.expose-feed-health-details` (local profile only) <!-- pragma: allowlist secret -->
- Does not implement GTFS import (T1-ING) or touch mobile/iOS

## T1-ING notes (integrating)

- Module `backend/ingestion`, Flyway `V3__gtfs_schedule.sql`, schedule REST APIs
- Must coexist with REG feed-health properties and existing GTFS-RT fixtures (no RT ingestion yet) <!-- pragma: allowlist secret -->

## T2-RT notes (PR ready)

- Module `backend/realtime`: trusted local GTFS-RT parse, freshness vs `proposedMaxAgeSeconds`,
  departures merge, vehicles (no invented GPS), alerts; ADR 0012
- Live NTA still disabled; synthetic Aurora packs only
- Unit tests: `:realtime:test` 8/8 PASS (delay, cancel, stale, no-gps)

