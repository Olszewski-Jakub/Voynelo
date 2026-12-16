# Progress — Voynelo Ireland MVP <!-- pragma: allowlist secret -->

Updated: 16 December 2026 (Europe/Dublin)

## Integrated on `cursor/mvp-integration-886f`

- **T0-IOS GREEN:** https://github.com/Olszewski-Jakub/Voynelo/actions/runs/49825021727 (K/N + Xcode simulator success on `macos-latest` after Swift NSError bridge) <!-- pragma: allowlist secret -->
- T1-GTFS / T1-REG / T1-ING schedule stack — combined `./gradlew test` PASS
- T2 synthetic GTFS-RT packs — `make validate-aurora-gtfsrt` PASS <!-- pragma: allowlist secret -->
- iOS Swift `KotlinException`→`NSError` bridge + arm64 CI (PR #11)
- **T3-OTP** tiny Aurora graph + `POST /v1/journeys/plan` — smoke PASS (WALK + B1 BUS real itineraries)

## In flight

- T2-RT adapter specialist running
- T4-KMP PR #13 (`cursor/phase-4-kmp-nearby-886f`) — shared schedule clients ready for T5-AND rebase
- Phase 5 native UI / Phase 6 ops / Phase 7 QA not started

## Next

1. Confirm iOS CI green
2. Integrate T2-RT; land T4-KMP PR #13 so T5-AND can rebase onto SharedSdk
3. Android/iOS product screens, ops, QA

## T4-KMP — shared schedule clients (this PR)

Branch: `cursor/phase-4-kmp-nearby-886f` → `cursor/mvp-integration-886f`

### Scope completed

- Ktor clients + kotlinx.serialization models for `/v1/stops/nearby`, `/v1/search`,
  `/v1/routes/{provider}/{feed}/{id}`, `/v1/stops/.../departures` (OpenAPI 1.2.0 shapes)
- Use cases: `GetNearbyStopsUseCase`, `GetStopDeparturesUseCase`, `SearchScheduleUseCase`,
  `GetRouteDetailUseCase`
- Control-compatible `Nearby` / `Departures` controllers + loaders for native ViewModels
- Koin wiring via `sharedModule` / `SharedSdk` accessors (no provider keys in binaries)
- Typed `AppError` (+ `NotFound`, `Offline`); no Ireland-hardcoded providers
- Offline cache: `InMemoryScheduleCache` for last-fetched nearby + departures; Room entity
  stubs reserved (`ScheduleCacheEntities`) — Room DAO/KSP follow-up
- Shared unit tests with MockEngine OpenAPI-shaped JSON (incl. overnight `25:15:00`)
- Light Android wiring: `NearbyScreen` + nav from coverage using SYNTHETIC demo coords <!-- pragma: allowlist secret -->
  (Aurora College Green canvas); T5-AND owns Compose polish / real location

### Commands / results

```bash
cd mobile && ./gradlew :shared:testDebugUnitTest :androidApp:assembleDebug --no-daemon
# BUILD SUCCESSFUL in 2m 7s — assembleDebug OK
cd mobile && ./gradlew :shared:testDebugUnitTest --no-daemon
# BUILD SUCCESSFUL — 13 tests, 0 failures (CoverageRepositoryTest + ScheduleRepositoryTest)
```

### Acceptance checklist

| Criterion | Status |
| --- | --- |
| `:shared` tests PASS | YES (13 tests, 0 failures) |
| Android still compiles | YES (`:androidApp:assembleDebug`) |
| Clear API surface for native UIs | YES (`SharedSdk` + Control controllers) |
| No live/invented data | YES (demo base URL + synthetic fixtures) | <!-- pragma: allowlist secret -->
| No backend rewrites | YES |

### Known limitations / follow-up

- Room KMP persistence for schedule cache not wired (in-memory only)
- Android nearby uses fixed demo lat/lon — not device GPS (T5-AND) <!-- pragma: allowlist secret -->
- Journey planning / live viewport use cases deferred to later Phase 4 slices
