# Progress — Voynelo Ireland MVP <!-- pragma: allowlist secret -->

Updated: 16 December 2026 (Europe/Dublin)
Orchestrator: `bc-d6a865d6-7d9f-46fb-9973-3fd5018b886f`
Tip: `187ef6f` on `cursor/mvp-integration-886f`

## Integrated

- T1–T3 schedule/RT/OTP; T4-KMP + T4-JRN (#21) + T4-FAV (#20)
- T5-IOS / T5-AND native product surfaces (nearby/search/departures/route/journey/coverage)
- Vehicle observation history (Flyway V4, 14-day retention)
- T6-QA (#19) feed bounds + smoke/deps hardening
- T6-OBS (#22): structured HTTP logs, readiness, Micrometer, OPS_RUNBOOK
- #23 JourneyService pbx + JSON facade cherry-picked; Room iOS `ExperimentalForeignApi` OptIn

## Honest product gaps (P0 wave in flight)

- No vehicles / alerts Compose or SwiftUI screens yet (SharedSdk ready)
- iOS favourites still ephemeral (`LocalFavouritesStore`); SharedSdk Room unused on iOS
- Android Room favourites exist but no Favourites tab
- RELEASE_CHECKLIST §C corrected to match

## Verification

| Gate | Result |
| --- | --- |
| Tip `abff2c7` backend `test` | PASS |
| Tip `abff2c7` `android-and-shared` | PASS |
| Tip `abff2c7` gitleaks + dependency-scan | PASS |
| Tip `abff2c7` ios | was PENDING behind stale runner; superseded by `187ef6f` push |
| Local VehicleHistoryIT + smoke LIVE | PASS (earlier this session) |

## Specialists (concurrency 4/4)

| Task | Agent | Status |
| --- | --- | --- |
| T5-AND-RT vehicles/alerts Compose | `bc-2f65d228` | RUNNING |
| T5-IOS-RT vehicles/alerts SwiftUI | `bc-affb1e21` | RUNNING |
| T5-IOS-FAV Room wire | `bc-c3e6aae0` | RUNNING |
| T5-AND-FAV Favourites tab | `bc-9c051aa6` | RUNNING |

## Capability set (honest)

Implemented backend/synthetic: coverage, nearby_stops, search, departures,
journey_planning, live_vehicles API, disruptions API, favourites persistence (Android).
Native UI incomplete for vehicles/alerts/favourites list (iOS persist).
Live NTA polling remains disabled. `xx-aurora` is SYNTHETIC/DEMO only. <!-- pragma: allowlist secret -->

## Added on tip this wave

- `JourneyPlanIT` (OTP-disabled → 503 UNAVAILABLE, validation errors)
- Android nearby surfaces `ScheduleDataSource.STALE` distinctly from CACHE

## Next

1. Await tip CI on `187ef6f` including ios (OptIn should unblock K/N)
2. Integrate specialist PRs when green
3. Humans: licence / NTA key; no merge to main
