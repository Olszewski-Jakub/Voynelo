# Progress — Voynelo Ireland MVP <!-- pragma: allowlist secret -->

Updated: 16 December 2026 (Europe/Dublin)
Tip: `25ee7d1`

## Integrated

- Phases 1–3; T4-KMP; T5-IOS (#15); T5-AND (#17)
- iOS K/N compile fixes (CoverageIosFacade, EpochClock, CoverageBridge)
- Closed superseded PRs #7, #13, #14, #16, #18

## In flight (4/4)

- T6-QA, T4-FAV, T6-OBS, T4-JRN (journey/vehicles SharedSdk)

## Verification

### T4-JRN (this PR)
- SharedSdk: `PlanJourneyUseCase` + `KtorJourneyRepository` (POST /v1/journeys/plan; honest NO_ROUTE/UNAVAILABLE)
- SharedSdk: `GetVehiclePositionsUseCase` + `GetServiceAlertsUseCase` (GET /v1/vehicles, GET /v1/alerts as disruptions)
- Android planner wired to SharedSdk; local `KtorJourneyApi` removed
- iOS planner uses `JourneyService` → SharedSdk when VoyneloShared linked; K/N verify macOS CI only <!-- pragma: allowlist secret -->
- Commands: `cd mobile && ./gradlew :shared:testDebugUnitTest` PASS; `:androidApp:assembleDebug` + `:androidApp:testDebugUnitTest` PASS


- Local make test / Aurora validators / verify-dev PASS (earlier this turn)
- Tip CI on `25ee7d1` in progress (ios critical)

## Next

1. Integrate QA / favourites / observability / journey PRs
2. Confirm tip ios green after K/N fixes
3. Complete RELEASE_CHECKLIST; human gates for main/live NTA/deploy
