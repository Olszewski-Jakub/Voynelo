# Agent task board <!-- pragma: allowlist secret -->

Updated: 16 December 2026 (Europe/Dublin)
Orchestrator: `bc-d6a865d6-7d9f-46fb-9973-3fd5018b886f`
Integration branch: `cursor/mvp-integration-886f`

## Concurrency

Prefer ≤4 concurrent specialist cloud VMs.

## Task table

| ID | Phase | Owner | Branch | Status | Depends on | Acceptance |
| --- | --- | --- | --- | --- | --- | --- |
| T0-ENV | 0 | prior setup agent | `cursor/dev-environment-c2f0` | DONE (merged #1) | — | JDK/Android/Docker/PostGIS verify |
| T0-FOUND | 0 | foundation agent | `cursor/phase-0-engineering-foundation-d374` | DONE (merged #2) | T0-ENV | backend/mobile scaffolds, smoke |
| T0-CI | 0 | foundation agent | `cursor/phase-0-ci-fixes-d374` | DONE (merged #3) | T0-FOUND | CI hardening |
| T1-GTFS | 1 | `bc-ceed9552-56a5-5b70-a3ac-db5c5b35ef2a` | `cursor/phase-1-synthetic-gtfs-886f` | DONE (integrated) | T0-FOUND | Synthetic GTFS pack <!-- pragma: allowlist secret --> |
| T1-REG | 1 | `bc-167f672f-a28c-5ac2-a4f9-ec50e27b0f5e` | `cursor/phase-1-registry-health-886f` | DONE (integrated @ `3fc2fbe`) | T0-FOUND | Manifest hardening, attribution, feed health |
| T1-ING | 1 | `bc-b98accac-818b-55ea-aa76-f92e540bf01c` | `cursor/phase-1-gtfs-ingestion-886f` | PR #8 (await CI after test fix) | T0-FOUND + T1-GTFS | Parser, atomic import, schedule APIs <!-- pragma: allowlist secret --> |
| T0-IOS | 0/5 | `bc-5c404bbd-6956-5382-b892-fd018b78fb30` | integration | RUNNING (scheme XML fixed @ `381b151`) | T0-FOUND | macOS CI green or honest blocker |
| T2-RTFX | 2 | orchestrator | `cursor/phase-2-gtfsrt-fixtures-886f` | DONE (integrated @ `3160de3`) | T1-GTFS | Synthetic GTFS-RT protobuf packs <!-- pragma: allowlist secret --> |
| T3-OTP | 3 | `bc-5a3f1c29-a120-57ed-8b96-d9d944c38f39` | `cursor/phase-3-otp-tiny-graph-886f` | PR #10 (rebased onto integration) | T1-GTFS | Tiny OTP graph + real plan smoke |

## Notes

- Prefer PRs targeting `cursor/mvp-integration-886f`
- Live NTA polling remains disabled
- ADR numbers: `0009` ingest (on T1-ING), `0010` registry health, `0011` OTP tiny graph
