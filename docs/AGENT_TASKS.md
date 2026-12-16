# Agent task board <!-- pragma: allowlist secret -->

Updated: 16 December 2026 (Europe/Dublin)
Orchestrator: `bc-d6a865d6-7d9f-46fb-9973-3fd5018b886f`
Integration branch: `cursor/mvp-integration-886f`

## Concurrency

Active specialist slots: **0 / 4** (wave 1 launching)

## Task table

| ID | Phase | Owner | Branch | Status | Depends on | Acceptance |
| --- | --- | --- | --- | --- | --- | --- |
| T0-ENV | 0 | prior setup agent | `cursor/dev-environment-c2f0` | DONE (merged #1) | — | JDK/Android/Docker/PostGIS verify |
| T0-FOUND | 0 | foundation agent | `cursor/phase-0-engineering-foundation-d374` | DONE (merged #2) | T0-ENV | backend/mobile scaffolds, smoke |
| T0-CI | 0 | foundation agent | `cursor/phase-0-ci-fixes-d374` | DONE (merged #3) | T0-FOUND | CI hardening; main CI re-running |
| T1-GTFS | 1 | wave-1 demo-data agent | `cursor/phase-1-synthetic-gtfs-886f` | DONE (PR open) | T0-FOUND | Complete labelled synthetic GTFS (+ tiny OSM notes) <!-- pragma: allowlist secret --> |
| T1-ING | 1 | wave-1 ingestion agent | `cursor/phase-1-gtfs-ingestion-886f` | QUEUED | T0-FOUND (demo GTFS parallel) | Parser, atomic import, PostGIS, schedule APIs <!-- pragma: allowlist secret --> |
| T1-REG | 1 | wave-1 registry agent | `cursor/phase-1-registry-health-886f` | QUEUED | T0-FOUND | Manifest hardening, attribution, feed health metrics |
| T0-IOS | 0/5 | wave-1 iOS CI agent | `cursor/phase-0-ios-ci-886f` | QUEUED | T0-FOUND | Real macOS CI green or honest failure + fix |

## Wave 1 notes

- Do **not** rebuild Phase 0 modules already on `main`
- Prefer PRs targeting `cursor/mvp-integration-886f` (or `main` if integration not yet pushed)
- Orchestrator integrates validated diffs onto the integration branch locally
- Live NTA polling remains disabled

## Completed / external (do not reassign)

- Environment install/start/verify scripts
- Modular monolith skeleton, ADRs 0001–0008
- Coverage / capabilities / routing-status APIs
- KMP coverage loader + Android/iOS coverage UI scaffolds
