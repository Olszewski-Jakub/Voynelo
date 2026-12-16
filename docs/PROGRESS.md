# Progress — Voynelo Ireland MVP <!-- pragma: allowlist secret -->

Updated: 16 December 2026 (Europe/Dublin)
Orchestrator: `bc-d6a865d6-7d9f-46fb-9973-3fd5018b886f`
Tip: `ead5dc6` on `cursor/mvp-integration-886f`
Specialist: T5-IOS-RT on `cursor/phase-5-ios-rt-886f`

## Integrated

- T1–T3 schedule/RT/OTP; T4-KMP + T4-JRN (#21) + T4-FAV (#20)
- T5-IOS / T5-AND native product surfaces (nearby/search/departures/route/journey/coverage)
- Vehicle observation history (Flyway V4, 14-day retention)
- T6-QA (#19) feed bounds + smoke/deps hardening
- T6-OBS (#22): structured HTTP logs, readiness, Micrometer, OPS_RUNBOOK
- #23 JourneyService pbx + JSON facade cherry-picked; Room iOS `ExperimentalForeignApi` OptIn

## T5-IOS-RT (this branch)

SwiftUI Live tab: vehicles (GPS-only rows) + service alerts/disruptions.
SharedSdk `RealtimeIosFacade` mirrors Journey/Coverage facades. Demo banner
and `xx-aurora.transit` feed defaults live in the iOS app layer only — no
Ireland/NTA rules in shared modules; live NTA remains off.

### Verification

| Gate | Result |
| --- | --- |
| pbxproj ↔ all iosApp Swift sources (21 files) | PASS — Linux coherence script | <!-- pragma: allowlist secret -->
| `:shared:compileKotlinIosSimulatorArm64` | PASS (includes `RealtimeIosFacade`) |
| `:shared:testDebugUnitTest --tests '*RealtimeRepositoryTest'` | PASS |
| `xcodebuild` iOS Simulator | NOT RUN — Linux agent; macOS CI required (`.github/workflows/ios.yml`) |

### Known limitations

- MapLibre markers out of scope — list rows only; finite GPS required
- Empty alert list is not shown as “all clear”; stale notes remain visible
- Android Compose RT surfaces still pending (T5-AND-RT)

## Honest product gaps (remaining)

- Android vehicles / alerts Compose screens still pending (T5-AND-RT)
- iOS favourites still ephemeral (`LocalFavouritesStore`); SharedSdk Room unused on iOS
- Android Room favourites exist but no Favourites tab

## Verification (integration tip)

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
| T5-IOS-RT vehicles/alerts SwiftUI | `bc-affb1e21` | IN REVIEW (PR #25) |
| T5-IOS-FAV Room wire | `bc-c3e6aae0` | RUNNING |
| T5-AND-FAV Favourites tab | `bc-9c051aa6` | RUNNING |

## Capability set (honest)

Implemented backend/synthetic: coverage, nearby_stops, search, departures,
journey_planning, live_vehicles API, disruptions API, favourites persistence (Android).
iOS SwiftUI Live vehicles/alerts surfaces: this branch (T5-IOS-RT).
Native UI still incomplete for Android vehicles/alerts and Favourites list (iOS persist).
Live NTA polling remains disabled. `xx-aurora` is SYNTHETIC/DEMO only. <!-- pragma: allowlist secret -->

## Added on tip this wave

- `JourneyPlanIT` (OTP-disabled → 503 UNAVAILABLE, validation errors)
- Android nearby surfaces `ScheduleDataSource.STALE` distinctly from CACHE

## Next

1. macOS CI must compile this PR’s Swift + SharedSdk framework
2. Integrate specialist PRs when green (T5-AND-RT for Android parity)
3. Humans: licence / NTA key; no merge to main
