# Progress — Voynelo Ireland MVP <!-- pragma: allowlist secret -->

Updated: 16 December 2026 (Europe/Dublin)
Orchestrator: `bc-d6a865d6-7d9f-46fb-9973-3fd5018b886f`
Tip: `abff2c7` on `cursor/mvp-integration-886f`

## Integrated

- T1–T3 schedule/RT/OTP; T4-KMP + T4-JRN (#21) + T4-FAV (#20)
- T5-IOS / T5-AND native product surfaces
- Vehicle observation history (Flyway V4, 14-day retention)
- T6-QA (#19) feed bounds + smoke/deps hardening
- T6-OBS (#22): structured HTTP logs, readiness, Micrometer, OPS_RUNBOOK

## In progress / specialist PRs

- **T5-AND-RT** (`cursor/phase-5-android-rt-886f`): Android Compose Vehicles + Alerts
  screens wired to SharedSdk `GetVehiclePositionsUseCase` / `GetServiceAlertsUseCase`.
  Synthetic Aurora only (`DemoRealtimeFeeds` in androidApp). GPS never invented;
  freshness/provenance shown; empty/error/offline honest. Nav tabs + Coverage links.
  Verification (this branch):
  - `cd mobile && ./gradlew :shared:testDebugUnitTest :androidApp:testDebugUnitTest :androidApp:assembleDebug --no-daemon` → **PASS**
  - New ViewModel tests: Vehicles (GPS filter / empty / offline), Alerts (map / empty / offline)

## Verification (local)

| Gate | Result |
| --- | --- |
| VehicleHistoryIT + GtfsRt* + feed-source + ops tests | PASS |
| `make smoke` | PASS — 1 LIVE vehicle, 1 LIVE alert, journey 503 UNAVAILABLE |
| Shared + Android after #20/#21 | PASS |
| T5-AND-RT shared + androidApp unit + assembleDebug | PASS |

## Tip CI (`abff2c7`)

- gitleaks + dependency-scan: SUCCESS
- backend test / android-and-shared: IN PROGRESS
- ios: awaiting / reconfirm (historically green on `82a1058`)

## Capability set (honest)

Implemented: coverage, favourites_local, nearby_stops, search, departures,
journey_planning, live_vehicles, disruptions (local/synthetic RT only).
Live NTA polling remains disabled. `xx-aurora` is SYNTHETIC/DEMO only. <!-- pragma: allowlist secret -->

## Next

1. Wait for tip CI including ios on `abff2c7`
2. Humans: licence / NTA key before live enablement; no merge to main
