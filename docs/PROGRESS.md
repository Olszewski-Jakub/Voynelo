# Progress — Voynelo Ireland MVP <!-- pragma: allowlist secret -->

Updated: 16 December 2026 (Europe/Dublin)
Orchestrator: `bc-d6a865d6-7d9f-46fb-9973-3fd5018b886f`

## Integrated on `cursor/mvp-integration-886f`

- T1 schedule stack; T2 synthetic GTFS-RT + local adapter; T3-OTP journey plan
- T4-KMP SharedSdk nearby/departures/search/route clients
- **T4-JRN** SharedSdk journey plan + vehicles/alerts clients (#21)
- T5-IOS SwiftUI product surfaces; T5-AND Compose nearby/product surfaces
- Bounded **vehicle observation history** (Flyway V4, 14-day retention, no invented GPS)
- Smoke covers vehicles (GPS-only) + service alerts with pinned RT evaluation instant
- **T6-QA** (#19): feed path/zip bounds hardening, smoke journey curl repair, GTFS-RT deps helper

## Orchestrator verify (recent)

| Command | Result |
| --- | --- |
| VehicleHistoryIT + GtfsRt* + feed-source security unit tests | PASS |
| `make smoke` | PASS — vehicles 1 LIVE_OPERATOR, alerts 1 LIVE_OPERATOR, journey 503 UNAVAILABLE |
| T4-JRN `:shared:testDebugUnitTest` / Android assemble (specialist) | PASS |
| Local `xcodebuild` | **NOT RUN** (Linux; macOS CI) |
| Live NTA | **NOT RUN** |

## Pending

- **T4-FAV** PR #20 — Room KMP favourites + offline/stale cache
- **T6-OBS** still in flight

## Capability set (honest)

Implemented: coverage, favourites_local, nearby_stops, search, departures,
journey_planning, live_vehicles, disruptions (local/synthetic RT only).
Live NTA polling remains disabled. `xx-aurora` is SYNTHETIC/DEMO only. <!-- pragma: allowlist secret -->

## Next

1. Land T4-FAV #20; land T6-OBS when ready
2. Reconfirm macOS `ios` CI on tip
3. Humans: licence / NTA key before live enablement; no merge to main
