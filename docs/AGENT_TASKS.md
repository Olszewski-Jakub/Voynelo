# Agent task board <!-- pragma: allowlist secret -->

Updated: 16 December 2026 (Europe/Dublin)
Orchestrator: `bc-d6a865d6-7d9f-46fb-9973-3fd5018b886f`
Integration branch: `cursor/mvp-integration-886f`

## Concurrency

Active specialist slots: **3 / 4** (T1-GTFS + T3-OTP done on their branches; others running)

## Task table

| ID | Phase | Owner | Branch | Status | Depends on | Acceptance |
| --- | --- | --- | --- | --- | --- | --- |
| T0-ENV | 0 | prior setup agent | `cursor/dev-environment-c2f0` | DONE (merged #1) | — | JDK/Android/Docker/PostGIS verify |
| T0-FOUND | 0 | foundation agent | `cursor/phase-0-engineering-foundation-d374` | DONE (merged #2) | T0-ENV | backend/mobile scaffolds, smoke |
| T0-CI | 0 | foundation agent | `cursor/phase-0-ci-fixes-d374` | DONE (merged #3) | T0-FOUND | CI hardening; main CI re-running |
| T1-GTFS | 1 | `bc-ceed9552-56a5-5b70-a3ac-db5c5b35ef2a` | `cursor/phase-1-synthetic-gtfs-886f` | DONE (PR #6 integrated) | T0-FOUND | Complete labelled synthetic GTFS (+ tiny OSM notes) <!-- pragma: allowlist secret --> |
| T1-ING | 1 | `bc-b98accac-818b-55ea-aa76-f92e540bf01c` | `cursor/phase-1-gtfs-ingestion-886f` | RUNNING | T0-FOUND + T1-GTFS | Parser, atomic import, PostGIS, schedule APIs <!-- pragma: allowlist secret --> |
| T1-REG | 1 | `bc-167f672f-a28c-5ac2-a4f9-ec50e27b0f5e` | `cursor/phase-1-registry-health-886f` | PR | T0-FOUND | Manifest hardening, attribution, feed health metrics |
| T0-IOS | 0/5 | `bc-5c404bbd-6956-5382-b892-fd018b78fb30` | `cursor/phase-0-ios-ci-886f` | RUNNING (PR #5 merged); concurrency fixed | T0-FOUND | Real macOS CI green or honest failure + fix |
| T3-OTP | 3 | `bc-5a3f1c29-a120-57ed-8b96-d9d944c38f39` | `cursor/phase-3-otp-tiny-graph-886f` | DONE (PR #10) | T1-GTFS | Tiny OTP graph + GraphQL plan + `/v1/journeys/plan` |

## Wave 1 notes

- Do **not** rebuild Phase 0 modules already on `main`
- Prefer PRs targeting `cursor/mvp-integration-886f` (or `main` if integration not yet pushed)
- Orchestrator integrates validated diffs onto the integration branch locally
- Live NTA polling remains disabled

## Orchestrator actions (this session)

- Integrated T1-GTFS PR #6; retargeted `xx-aurora` schedule URL to zip
- Set `ios.yml` cancel-in-progress off so K/N + Xcode jobs survive integrate pushes
- Launched T3-OTP on free slot after T1-GTFS completed

## Completed / external (do not reassign)

- Environment install/start/verify scripts
<<<<<<< HEAD
- Modular monolith skeleton, ADRs 0001–0008 (T1-REG adds 0010)
=======
- Modular monolith skeleton, ADRs 0001–0008 (+ 0011 OTP tiny graph)
>>>>>>> fdd0f65 (Document T3-OTP tiny graph progress and ADR 0011.)
- Coverage / capabilities / routing-status APIs
- KMP coverage loader + Android/iOS coverage UI scaffolds

## T1-REG notes

- PR targets `cursor/mvp-integration-886f`
- Does not implement GTFS import (T1-ING) or touch mobile/iOS
- Feed health details: `voynelo.expose-feed-health-details` (local profile only) <!-- pragma: allowlist secret -->
