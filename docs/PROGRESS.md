# Progress — Voynelo Ireland MVP <!-- pragma: allowlist secret -->

Updated: 16 December 2026 (Europe/Dublin)
Orchestrator: `bc-d6a865d6-7d9f-46fb-9973-3fd5018b886f`
Tip: merging T5-AND-FAV (#24)

## Integrated

- T1–T3 schedule/RT/OTP; T4-KMP + T4-JRN (#21) + T4-FAV (#20)
- T5-IOS / T5-AND native product surfaces
- Vehicle observation history (Flyway V4)
- T6-QA (#19), T6-OBS (#22), JourneyService pbx (#23) + Room iOS OptIn
- JourneyPlanIT + Android nearby STALE vs CACHE
- **T5-AND-FAV (#24): Android Favourites tab (list/remove/reorder)**

## Product gaps remaining (P0)

- Vehicles / alerts Compose + SwiftUI screens (specialists running)
- iOS favourites still ephemeral (T5-IOS-FAV running)

## Specialists

| Task | Agent | Status |
| --- | --- | --- |
| T5-AND-FAV | bc-9c051aa6 | DONE — integrating #24 |
| T5-AND-RT | bc-2f65d228 | RUNNING |
| T5-IOS-RT | bc-affb1e21 | RUNNING |
| T5-IOS-FAV | bc-c3e6aae0 | RUNNING |

## Next

1. Tip CI green including ios
2. Integrate remaining P0 UI PRs
3. Humans: licence / NTA key; no merge to main
