# Progress — Voynelo Ireland MVP <!-- pragma: allowlist secret -->

Updated: 16 December 2026 (Europe/Dublin)
Orchestrator: `bc-d6a865d6-7d9f-46fb-9973-3fd5018b886f`

## Integrated on `cursor/mvp-integration-886f`

- T1 schedule stack; T2 synthetic GTFS-RT + local adapter; T3-OTP journey plan
- T4-KMP SharedSdk nearby/departures/search/route clients
- T5-IOS SwiftUI product surfaces; T5-AND Compose nearby/product surfaces
- Bounded **vehicle observation history** (Flyway V4, 14-day retention, no invented GPS)
- Smoke covers vehicles (GPS-only) + service alerts with pinned RT evaluation instant
- **T6-QA** (#19): feed path/zip bounds hardening, smoke journey curl repair, GTFS-RT deps helper

## T4-FAV (PR #20 → integration)

- Room KMP local stop/route favourites; SharedSdk CRUD/observe; privacy-first (no server sync)
- Offline/stale cache policy for nearby + departures (`CACHE` / `STALE`; hard TTL miss; no invented GPS/ETAs)
- `./gradlew :shared:testDebugUnitTest` → 20 tests PASS (specialist evidence)

## T6-QA landed (`cursor/phase-7-qa-security-886f`)

1. `GtfsFeedSource` / `TrustedRtFeedSource`: reject symlinks, real-path trusted roots, bound actual uncompressed ZIP bytes + regression tests
2. `make smoke` journey-plan: pragma after `\` no longer truncates curl
3. `ensure-aurora-gtfsrt-deps` for `validate-aurora-gtfsrt`

## Orchestrator verify (this turn)

| Command | Result |
| --- | --- |
| `:realtime:test` + `:app:test` (VehicleHistoryIT, GtfsRt*) | PASS |
| `make smoke` | PASS — vehicles 1 LIVE_OPERATOR, alerts 1 LIVE_OPERATOR, journey 503 UNAVAILABLE |
| T6-QA `make test` / `verify` / validators / `smoke-otp` | PASS (specialist evidence) |
| Local `xcodebuild` | **NOT RUN** (Linux) |
| Live NTA | **NOT RUN** (disabled; no key used) |

## In flight

- T4-FAV (`bc-bb042459`) PR #20 open — rebase onto tip
- T6-OBS (`bc-5d7d81a3`), T4-JRN (`bc-37364df7`)

## Capability set (honest)

Implemented: coverage, favourites_local, nearby_stops, search, departures,
journey_planning, live_vehicles, disruptions (local/synthetic RT only).
Live NTA polling remains disabled. `xx-aurora` is SYNTHETIC/DEMO only. <!-- pragma: allowlist secret -->

## Next

1. Integrate T4-FAV / T6-OBS / T4-JRN when PRs ready
2. Reconfirm macOS `ios` CI on tip
3. Humans: licence / NTA key before any live enablement; no merge to main
