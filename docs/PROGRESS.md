# Progress — Voynelo Ireland MVP <!-- pragma: allowlist secret -->

Updated: 16 December 2026 (Europe/Dublin)
Orchestrator: `bc-d6a865d6-7d9f-46fb-9973-3fd5018b886f`

## Integrated on `cursor/mvp-integration-886f`

- T1 schedule stack; T2 synthetic GTFS-RT + local adapter; T3-OTP journey plan
- T4-KMP SharedSdk nearby/departures/search/route clients
- T5-IOS SwiftUI product surfaces; T5-AND Compose nearby/product surfaces
- Bounded **vehicle observation history** (Flyway V4, 14-day retention, no invented GPS)
- Smoke covers vehicles (GPS-only) + service alerts with pinned RT evaluation instant

## Pending integrate

- **T6-QA** PR #19 (`cursor/phase-7-qa-security-886f`) — feed bounds + smoke/deps fixes + RELEASE evidence
- T4-FAV / T6-OBS / T4-JRN specialists still in flight

## Orchestrator verify (this turn)

| Command | Result |
| --- | --- |
| `:realtime:test` + `:app:test` (VehicleHistoryIT, GtfsRt*) | PASS |
| `make smoke` | PASS — vehicles 1 LIVE_OPERATOR, alerts 1 LIVE_OPERATOR, journey 503 UNAVAILABLE |

## Capability set (honest)

Implemented: coverage, favourites_local, nearby_stops, search, departures,
journey_planning, live_vehicles, disruptions (local/synthetic RT only).
Live NTA polling remains disabled. `xx-aurora` is SYNTHETIC/DEMO only. <!-- pragma: allowlist secret -->

## Next

1. Land T6-QA #19 into integration; resolve smoke overlap carefully
2. Integrate T4-FAV / T6-OBS / T4-JRN when PRs ready
3. Reconfirm macOS `ios` CI on tip
4. Humans: licence / NTA key before any live enablement; no merge to main
